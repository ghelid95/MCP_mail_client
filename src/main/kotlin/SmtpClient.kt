package dev.ru.ghelid

import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.Socket
import java.util.Base64
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

data class EmailConfig(
    val smtpHost: String,
    val smtpPort: Int,
    val username: String,
    val password: String,
    val useTls: Boolean = true
)

data class Email(
    val from: String,
    val to: String,
    val subject: String,
    val body: String
)

class SmtpClient(private val config: EmailConfig) {

    fun sendEmail(email: Email): Result<String> {
        return try {
            val socket = if (config.useTls) {
                val socketFactory = SSLSocketFactory.getDefault() as SSLSocketFactory
                socketFactory.createSocket(config.smtpHost, config.smtpPort) as SSLSocket
            } else {
                Socket(config.smtpHost, config.smtpPort)
            }

            socket.use {
                val reader = BufferedReader(InputStreamReader(it.getInputStream()))
                val output = it.getOutputStream()

                // Read initial greeting
                val greeting = readResponse(reader)
                println("Server greeting: $greeting")
                checkResponse(greeting, "220", "Failed to connect to SMTP server")

                // EHLO command - use localhost as hostname
                val ehloResponse = sendCommand(output, reader, "EHLO localhost")
                checkResponse(ehloResponse, "250", "EHLO command failed")

                // AUTH LOGIN
                val authResponse = sendCommand(output, reader, "AUTH LOGIN")
                checkResponse(authResponse, "334", "AUTH LOGIN command failed")

                // Send username
                val encodedUsername = Base64.getEncoder().encodeToString(config.username.toByteArray())
                val userResponse = sendCommand(output, reader, encodedUsername)
                checkResponse(userResponse, "334", "Username authentication failed")

                // Send password
                val encodedPassword = Base64.getEncoder().encodeToString(config.password.toByteArray())
                val passResponse = sendCommand(output, reader, encodedPassword)
                checkResponse(passResponse, "235", "Password authentication failed")

                // MAIL FROM
                val mailFromResponse = sendCommand(output, reader, "MAIL FROM:<${email.from}>")
                checkResponse(mailFromResponse, "250", "MAIL FROM command failed")

                // RCPT TO
                val rcptToResponse = sendCommand(output, reader, "RCPT TO:<${email.to}>")
                checkResponse(rcptToResponse, "250", "RCPT TO command failed")

                // DATA
                val dataResponse = sendCommand(output, reader, "DATA")
                checkResponse(dataResponse, "354", "DATA command failed")

                // Send email headers and body
                output.write("From: ${email.from}\r\n".toByteArray())
                output.write("To: ${email.to}\r\n".toByteArray())
                output.write("Subject: ${email.subject}\r\n".toByteArray())
                output.write("MIME-Version: 1.0\r\n".toByteArray())
                output.write("Content-Type: text/plain; charset=UTF-8\r\n".toByteArray())
                output.write("\r\n".toByteArray())
                output.write("${email.body}\r\n".toByteArray())
                output.write(".\r\n".toByteArray())
                output.flush()

                val messageResponse = readResponse(reader)
                println("Message response: $messageResponse")
                checkResponse(messageResponse, "250", "Message send failed")

                // QUIT
                sendCommand(output, reader, "QUIT")

                Result.success("Email sent successfully!")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    private fun sendCommand(output: java.io.OutputStream, reader: BufferedReader, command: String): String {
        val displayCommand = if (command.length == 172 || command.length == 88) {
            // Hide encoded credentials in logs
            "[BASE64 CREDENTIAL]"
        } else {
            command
        }
        println("C: $displayCommand")

        output.write("$command\r\n".toByteArray())
        output.flush()
        val response = readResponse(reader)
        println("S: $response")
        return response
    }

    private fun checkResponse(response: String, expectedCode: String, errorMessage: String) {
        if (!response.startsWith(expectedCode)) {
            throw RuntimeException("$errorMessage. Server response: $response")
        }
    }

    private fun readResponse(reader: BufferedReader): String {
        val responses = mutableListOf<String>()
        var line: String?

        while (true) {
            line = reader.readLine() ?: break
            responses.add(line)

            // SMTP multi-line responses: "250-..." continues, "250 ..." is final
            if (line.length >= 4 && line[3] == ' ') {
                break
            }
        }

        return responses.joinToString("\n")
    }
}