package com.chestersolution.health.mcpserver;

import com.chestersolution.health.mcpserver.tool.DrugTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers the @Tool methods with the MCP server. Spring AI picks up this bean
 * and advertises the tools to every connected MCP client.
 */
@Configuration
public class McpToolsConfig {

    @Bean
    public ToolCallbackProvider drugToolsProvider(DrugTools drugTools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(drugTools)
                .build();
    }
}
