package com.arslan.shsna.utils

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Properties
import javax.mail.Authenticator
import javax.mail.Message
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage

object MailSender {
    private const val SENDER_EMAIL = "email@gmail.com"
    private const val SENDER_PASSWORD = "16_haneli_uygulama_sifresi_gelecek"

    suspend fun sendVerificationCode(recipientEmail: String, code: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val props = Properties().apply {
                    put("mail.smtp.auth", "true")
                    put("mail.smtp.starttls.enable", "true")
                    put("mail.smtp.host", "smtp.gmail.com")
                    put("mail.smtp.port", "587")
                }

                val session = Session.getInstance(props, object : Authenticator() {
                    override fun getPasswordAuthentication(): PasswordAuthentication {
                        return PasswordAuthentication(SENDER_EMAIL, SENDER_PASSWORD)
                    }
                })

                val message = MimeMessage(session).apply {
                    setFrom(InternetAddress(SENDER_EMAIL))
                    setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail))
                    subject = "Şifre Sıfırlama Kodu"
                    setText("Merhaba,\n\nŞifre sıfırlama kodunuz: $code\n\nBu kodu kimseyle paylaşmayın.")
                }

                Transport.send(message)
                true // Başarılı
            } catch (e: Exception) {
                e.printStackTrace()
                false // Başarısız
            }
        }
    }
}