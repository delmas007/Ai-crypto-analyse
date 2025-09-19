package com.example.mcp.service;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.exceptions.TelegramApiRequestException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
@RequiredArgsConstructor
@Getter
public class CryptoBot extends TelegramLongPollingBot {

    private final MyAIAgent agent;

    @Value("${telegram.bot.token}")
    private String botToken;

    @Value("${telegram.bot.username}")
    private String botUsername;

    private final ConcurrentHashMap<String, AtomicBoolean> processingMessages = new ConcurrentHashMap<>();

    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            String userMessage = update.getMessage().getText();
            String chatId = String.valueOf(update.getMessage().getChatId());

            // Créer une clé unique pour ce message
            String messageKey = chatId + "_" + update.getMessage().getMessageId();

            // Vérifier si ce message est déjà en cours de traitement
            AtomicBoolean isProcessing = processingMessages.computeIfAbsent(messageKey, k -> new AtomicBoolean(false));

            if (!isProcessing.compareAndSet(false, true)) {
                // Message déjà en cours de traitement, ignorer
                return;
            }

            try {
                // Indicateur de frappe
                sendTypingIndicator(chatId);

                // UNE SEULE requête à l'IA
                String response = agent.prompt(userMessage);

                // Affichage avec effet de frappe
                createUltraNaturalTypingEffect(chatId, response);

            } finally {
                // Nettoyer le flag de traitement
                processingMessages.remove(messageKey);
            }
        }
    }

    private void sendTypingIndicator(String chatId) {
        try {
            execute(SendChatAction.builder()
                    .chatId(chatId)
                    .action(String.valueOf(ActionType.TYPING))
                    .build());
        } catch (TelegramApiException e) {
            // Ignorer l'erreur du typing indicator
        }
    }

    private void createUltraNaturalTypingEffect(String chatId, String fullResponse) {
        try {
            // Envoyer un indicateur de réflexion
            SendMessage thinkingMessage = SendMessage.builder()
                    .chatId(chatId)
                    .text("🤔 *Analyse en cours...*")
                    .parseMode("Markdown")
                    .build();

            Message sentMessage = execute(thinkingMessage);
            Integer messageId = sentMessage.getMessageId();

            // Attendre pour simuler la réflexion
            sleep(2000);

            // Division intelligente du texte
            String[] segments = intelligentTextSplit(fullResponse);
            StringBuilder currentText = new StringBuilder();

            for (int i = 0; i < segments.length; i++) {
                currentText.append(segments[i]);

                // Ajouter indicateur seulement si pas fini
                String displayText = currentText.toString();
                if (i < segments.length - 1) {
                    displayText += " ⏳";
                }

                if (!updateMessage(chatId, messageId, displayText)) {
                    sendFallbackMessage(chatId, fullResponse);
                    return;
                }

                // Délai adaptatif mais limité pour éviter trop d'API calls
                if (i < segments.length - 1) {
                    sleep(Math.min(1200 + (segments[i].length() * 10), 3000));
                }
            }

        } catch (TelegramApiException e) {
            sendFallbackMessage(chatId, fullResponse);
        }
    }

    private String[] intelligentTextSplit(String text) {
        // Diviser de manière plus intelligente pour réduire le nombre d'updates
        // Objectif : 8-12 segments maximum

        // D'abord diviser par paragraphes
        String[] paragraphs = text.split("\\n\\n+");

        if (paragraphs.length <= 8) {
            // Si peu de paragraphes, les garder
            return paragraphs;
        } else {
            // Sinon, regrouper par blocs logiques
            List<String> segments = new ArrayList<>();
            StringBuilder currentSegment = new StringBuilder();

            for (int i = 0; i < paragraphs.length; i++) {
                if (currentSegment.length() > 0) {
                    currentSegment.append("\n\n");
                }
                currentSegment.append(paragraphs[i]);

                // Créer un segment tous les 2-3 paragraphes ou si trop long
                if ((i + 1) % 2 == 0 || currentSegment.length() > 800 || i == paragraphs.length - 1) {
                    segments.add(currentSegment.toString());
                    currentSegment.setLength(0);
                }
            }

            return segments.toArray(new String[0]);
        }
    }

    private boolean updateMessage(String chatId, Integer messageId, String text) {
        try {
            EditMessageText editMessage = EditMessageText.builder()
                    .chatId(chatId)
                    .messageId(messageId)
                    .text(text)
                    .parseMode("Markdown")
                    .build();

            execute(editMessage);
            return true;

        } catch (TelegramApiRequestException e) {
            if (e.getErrorCode() == 429) {
                // Rate limiting - attendre et réessayer UNE FOIS
                try {
                    int retryAfter = Math.min(extractRetryAfter(e.getMessage()), 5);
                    Thread.sleep(retryAfter * 1000);

                    execute(EditMessageText.builder()
                            .chatId(chatId)
                            .messageId(messageId)
                            .text(text)
                            .parseMode("Markdown")
                            .build());
                    return true;
                } catch (Exception retryException) {
                    return false;
                }
            }
            return false;
        } catch (TelegramApiException e) {
            return false;
        }
    }

    private int extractRetryAfter(String errorMessage) {
        try {
            String[] parts = errorMessage.split("retry after ");
            if (parts.length > 1) {
                return Integer.parseInt(parts[1].replaceAll("[^0-9]", ""));
            }
        } catch (Exception e) {
            // Ignorer
        }
        return 1;
    }

    private void sleep(int milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void sendFallbackMessage(String chatId, String response) {
        try {
            SendMessage message = SendMessage.builder()
                    .chatId(chatId)
                    .text(response)
                    .parseMode("Markdown")
                    .build();
            execute(message);
        } catch (TelegramApiException e) {
            // Dernière tentative sans Markdown
            try {
                SendMessage plainMessage = new SendMessage(chatId, response);
                execute(plainMessage);
            } catch (TelegramApiException ex) {
                throw new RuntimeException(ex);
            }
        }
    }

    // Méthode de nettoyage périodique (optionnel)
    @Scheduled(fixedRate = 300000) // Toutes les 5 minutes
    public void cleanupProcessingMessages() {
        processingMessages.clear();
    }

}
