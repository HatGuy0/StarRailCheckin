package com.mh.starrailcheckin.push.channels

import com.mh.starrailcheckin.push.PushChannelConfig
import com.mh.starrailcheckin.push.PushChannelType
import com.mh.starrailcheckin.push.PushPayload
import com.mh.starrailcheckin.push.PushSender
import java.util.Date
import java.util.Properties
import javax.mail.Authenticator
import javax.mail.Message
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage

/**
 * SMTP 邮件推送：基于 android-mail（javax.mail）。
 * 支持隐式 SSL（465）与 STARTTLS（587）；阻塞发送，由分发器在 IO 线程调用。
 */
object SmtpSender : PushSender {
    override val type: PushChannelType = PushChannelType.SMTP

    override fun send(config: PushChannelConfig, payload: PushPayload): Result<Unit> {
        val host = config.param("host")
        val user = config.param("user")
        val authCode = config.param("authCode")
        val from = config.param("from")
        val to = config.param("to")

        val recipients = MultiTarget.split(to)
        if (host.isBlank()) return Result.failure(IllegalArgumentException("未填写 SMTP 服务器地址"))
        if (user.isBlank()) return Result.failure(IllegalArgumentException("未填写登录账号"))
        if (authCode.isBlank()) return Result.failure(IllegalArgumentException("未填写授权码 / 密码"))
        if (from.isBlank()) return Result.failure(IllegalArgumentException("未填写发件邮箱"))
        if (recipients.isEmpty()) return Result.failure(IllegalArgumentException("未填写收件邮箱"))

        val ssl = config.param("ssl") == "true"
        val startTls = config.param("startTls") == "true"
        val trustAll = config.param("trustAll") == "true"
        val port = config.param("port").toIntOrNull() ?: when {
            ssl -> 465
            startTls -> 587
            else -> 25
        }

        return runCatching {
            val props = Properties().apply {
                put("mail.smtp.host", host)
                put("mail.smtp.port", port.toString())
                put("mail.smtp.auth", "true")
                put("mail.smtp.connectiontimeout", "15000")
                put("mail.smtp.timeout", "20000")
                put("mail.smtp.writetimeout", "15000")
                if (ssl) put("mail.smtp.ssl.enable", "true")
                if (startTls) put("mail.smtp.starttls.enable", "true")
                // 仅自签 / 内网证书链校验失败时由用户显式开启；默认关闭，保持证书校验。
                if (trustAll) {
                    put("mail.smtp.ssl.trust", "*")
                    put("mail.smtp.ssl.checkserveridentity", "false")
                }
            }

            val session = Session.getInstance(props, object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication =
                    PasswordAuthentication(user, authCode)
            })

            val message = MimeMessage(session).apply {
                setFrom(InternetAddress(from))
                setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipients.joinToString(",")))
                subject = payload.title
                setText(payload.body, "UTF-8")
                sentDate = Date()
            }
            Transport.send(message)
        }
    }
}
