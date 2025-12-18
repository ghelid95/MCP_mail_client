package dev.ru.ghelid

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking

fun main(): Unit = runBlocking {
    val smtpHost = System.getenv("SMTP_HOST") ?: "smtp.gmail.com"
    val smtpPort = System.getenv("SMTP_PORT")?.toIntOrNull() ?: 465
    val username = System.getenv("SMTP_USERNAME") ?: throw IllegalArgumentException("SMTP_USERNAME environment variable is required")
    val password = System.getenv("SMTP_PASSWORD") ?: throw IllegalArgumentException("SMTP_PASSWORD environment variable is required")
    val useTls = System.getenv("SMTP_USE_TLS")?.toBoolean() ?: true

    val emailConfig = EmailConfig(
        smtpHost = smtpHost,
        smtpPort = smtpPort,
        username = username,
        password = password,
        useTls = useTls
    )

    val server = EmailMcpServer(emailConfig)

    server.start()

    // Keep the server running until cancelled
    awaitCancellation()
}