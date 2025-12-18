package dev.ru.ghelid

import io.modelcontextprotocol.kotlin.sdk.server.*
import io.modelcontextprotocol.kotlin.sdk.types.*
import kotlinx.io.asSource
import kotlinx.io.asSink
import kotlinx.io.buffered
import kotlinx.serialization.json.*
import org.slf4j.LoggerFactory

class EmailMcpServer(private val emailConfig: EmailConfig) {
    private val logger = LoggerFactory.getLogger(EmailMcpServer::class.java)
    private val smtpClient = SmtpClient(emailConfig)

    suspend fun start() {
        val server = Server(
            serverInfo = Implementation(
                name = "email-mcp-server",
                version = "1.0.0"
            ),
            options = ServerOptions(
                capabilities = ServerCapabilities(
                    tools = io.modelcontextprotocol.kotlin.sdk.ServerCapabilities.Tools(listChanged = true)
                )
            )
        )

        server.addTool(
            name = "send_email",
            description = "Send an email via SMTP. Requires from, to, subject, and body fields.",
            inputSchema = ToolSchema(
                properties = buildJsonObject {
                    putJsonObject("from") {
                        put("type", "string")
                        put("description", "Sender email address")
                    }
                    putJsonObject("to") {
                        put("type", "string")
                        put("description", "Recipient email address")
                    }
                    putJsonObject("subject") {
                        put("type", "string")
                        put("description", "Email subject")
                    }
                    putJsonObject("body") {
                        put("type", "string")
                        put("description", "Email body content")
                    }
                },
                required = listOf("from", "to", "subject", "body")
            )
        ) { request ->
            handleSendEmail(request)
        }

        logger.info("Starting Email MCP Server")
        server.createSession(StdioServerTransport(System.`in`.asSource().buffered(), System.out.asSink().buffered()))
    }

    private fun handleSendEmail(request: CallToolRequest): CallToolResult {
        return try {
            val args = request.params.arguments as? JsonObject
                ?: return CallToolResult(
                    content = listOf(TextContent(text = "Error: Invalid arguments format")),
                    isError = true
                )

            val from = args["from"]?.jsonPrimitive?.content
                ?: return errorResponse("Missing 'from' field")

            val to = args["to"]?.jsonPrimitive?.content
                ?: return errorResponse("Missing 'to' field")

            val subject = args["subject"]?.jsonPrimitive?.content
                ?: return errorResponse("Missing 'subject' field")

            val body = args["body"]?.jsonPrimitive?.content
                ?: return errorResponse("Missing 'body' field")

            val email = Email(from = from, to = to, subject = subject, body = body)

            val result = smtpClient.sendEmail(email)

            result.fold(
                onSuccess = { message ->
                    logger.info("Email sent successfully: $message")
                    CallToolResult(
                        content = listOf(TextContent(text = "Success: $message"))
                    )
                },
                onFailure = { exception ->
                    logger.error("Failed to send email", exception)
                    errorResponse("Failed to send email: ${exception.message}")
                }
            )
        } catch (e: Exception) {
            logger.error("Error handling send_email request", e)
            errorResponse("Error: ${e.message}")
        }
    }

    private fun errorResponse(message: String): CallToolResult {
        return CallToolResult(
            content = listOf(TextContent(text = message)),
            isError = true
        )
    }
}