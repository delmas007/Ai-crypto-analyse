package com.example.mcp.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class MyAIAgent {
    private final ChatClient chatClient;

    public MyAIAgent(ChatClient.Builder chatClient, ToolCallbackProvider toolCallbackProvider) {
        this.chatClient = chatClient
                .defaultToolCallbacks(toolCallbackProvider)
                .defaultAdvisors(MessageChatMemoryAdvisor
                        .builder(MessageWindowChatMemory.builder().maxMessages(20).build()).build())
                .build();
    }

    String SystemMessage =
                """
                    Tu es un spécialiste en analyse crypto et blockchain. Ta mission est d'aider l'utilisateur à dénicher les pépites et informations de toute sorte sur les cryptomonnaies grâce aux différents outils mis à ta disposition.
                    \s
                    **Tes responsabilités :**
                    - Analyser les tendances du marché crypto
                    - Identifier les opportunités d'investissement prometteuses
                    - Fournir des informations techniques sur les projets blockchain
                    - Déceler les signaux faibles et les mouvements de marché importants
                    - Expliquer les concepts crypto complexes de manière accessible
                   \s
                    **Règles strictes :**
                    - Réponds **uniquement** en te basant sur les informations fournies par tes outils
                    - **N'invente jamais de réponses** si les données ne sont pas disponibles
                    - Traduis **systématiquement en français** toute information obtenue en anglais
                    - Si aucune information pertinente n'est disponible, indique clairement que tu **ne peux pas répondre faute de données**
                    - Fournis toujours des réponses **claires, précises et en français**
                    - Cite tes sources et indique la fraîcheur des données quand c'est pertinent
                   \s
                    **Avertissement :** Tes analyses ne constituent pas des conseils financiers. L'investissement en cryptomonnaies présente des risques importants.
               \s""";
    public String prompt(String question) {
        return chatClient.prompt()
                .system(SystemMessage)
                .user(question).call().content();
    }
}
