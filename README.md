# Email MCP Server

A simple Model Context Protocol (MCP) server that provides SMTP email sending capabilities.

## Features

- Send emails via SMTP
- Support for TLS/SSL connections
- Configurable SMTP settings via environment variables
- Built with Kotlin MCP SDK

## Prerequisites

- JDK 21 or higher
- Gradle

## Configuration

The server is configured using environment variables:

- `SMTP_HOST` - SMTP server hostname (default: smtp.gmail.com)
- `SMTP_PORT` - SMTP server port (default: 465)
- `SMTP_USERNAME` - SMTP username (required)
- `SMTP_PASSWORD` - SMTP password (required)
- `SMTP_USE_TLS` - Use TLS/SSL connection (default: true)

## Building

```bash
./gradlew build
```

## Running

Set the required environment variables and run:

```bash
export SMTP_USERNAME=your-email@gmail.com
export SMTP_PASSWORD=your-app-password
./gradlew run
```

Or on Windows:

```cmd
set SMTP_USERNAME=your-email@gmail.com
set SMTP_PASSWORD=your-app-password
gradlew.bat run
```

## Available Tools

### send_email

Send an email via SMTP.

**Parameters:**
- `from` (string, required) - Sender email address
- `to` (string, required) - Recipient email address
- `subject` (string, required) - Email subject
- `body` (string, required) - Email body content

**Example:**
```json
{
  "from": "sender@example.com",
  "to": "recipient@example.com",
  "subject": "Test Email",
  "body": "This is a test email sent via MCP."
}
```

## Gmail Configuration

If using Gmail, you'll need to:

1. Enable 2-factor authentication on your Google account
2. Generate an app-specific password at https://myaccount.google.com/apppasswords
3. Use the app password as `SMTP_PASSWORD`

## Notes

- For Gmail, use `smtp.gmail.com` on port `465` with TLS enabled
- For other providers, adjust the SMTP settings accordingly
- The server communicates via stdio (standard input/output) following the MCP protocol

## Dependencies

- Kotlin MCP SDK 0.8.1
- Ktor Client 3.0.3
- Kotlinx Coroutines 1.9.0
- Kotlinx Serialization 1.7.3
- SLF4J 2.0.9