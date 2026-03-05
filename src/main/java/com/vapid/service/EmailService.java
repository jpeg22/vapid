package com.vapid.service;

import javax.mail.*;
import javax.mail.internet.*;
import javax.mail.search.FlagTerm;

import com.vapid.config.ConfigLoader;

import java.io.IOException;
import java.util.List;
import java.util.Properties;

public class EmailService {

	private static final String SMTP_HOST = "smtp.gmail.com"; 
    private static final String SMTP_PORT = "587";
    private static final String SMTP_USER = ConfigLoader.get("email.smtp.user");
    private static final String SMTP_PASS = ConfigLoader.get("email.smtp.pass");
    
    public void sendArtifact(String targetEmail, String subject, String body) {
        Properties prop = new Properties();
        prop.put("mail.smtp.host", SMTP_HOST);
        prop.put("mail.smtp.port", SMTP_PORT);
        prop.put("mail.smtp.auth", "true");
        prop.put("mail.smtp.starttls.enable", "true");

        Session session = Session.getInstance(prop, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(SMTP_USER, SMTP_PASS);
            }
        });

        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(SMTP_USER));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(targetEmail));
            message.setSubject(subject);
            message.setText(body);

            Transport.send(message);
            System.out.println("[EMAIL] Successfully sent artifact to " + targetEmail);

        } catch (MessagingException e) {
            System.err.println("[EMAIL ERROR] Failed to send email. " + e.getMessage());
        }
    }
    
    public List<String> checkInboxAndGetTexts() throws Exception {
        List<String> replies = new java.util.ArrayList<>();
        String host = ConfigLoader.get("email.imap.host"); // Should be imap.gmail.com
        String user = ConfigLoader.get("email.smtp.user");
        String pass = ConfigLoader.get("email.smtp.pass");
        String authorizedSender = ConfigLoader.get("admin.email");
        
        Properties properties = new Properties();
        properties.put("mail.store.protocol", "imaps");
        properties.put("mail.imaps.host", host);
        properties.put("mail.imaps.port", ConfigLoader.get("email.imap.port"));

        try {
            Session session = Session.getInstance(properties);
            Store store = session.getStore("imaps");
            store.connect(host, user, pass);

            // Open the inbox with READ_WRITE access so we can mark messages as seen
            Folder inbox = store.getFolder("INBOX");
            inbox.open(Folder.READ_WRITE);

            // Search for UNREAD messages only
            Message[] messages = inbox.search(new FlagTerm(new Flags(Flags.Flag.SEEN), false));

            if (messages.length > 0) {
                System.out.println("[INBOX] Found " + messages.length + " new messages.");
            }

            for (Message message : messages) {
                // 1. Null-safe Sender Extraction
                Address[] fromAddresses = message.getFrom();
                String sender = (fromAddresses != null && fromAddresses.length > 0) 
                                ? fromAddresses[0].toString() 
                                : "";

                // 2. Defensive Check: Only process if we actually have a sender and it's YOU
                if (sender != null && !sender.isEmpty() && sender.toLowerCase().contains(authorizedSender.toLowerCase())) {
                	String body = getTextFromMessage(message);
                    
                    System.out.println("[INBOX] Raw Body Length: " + (body != null ? body.length() : 0));

                    // Use our new bulletproof scanner
                    if (isApproval(body)) {
                        System.out.println("[INBOX] Clean 'YES' detected! Stripping out email history.");
                        replies.add("YES");
                    } else {
                        System.out.println("[INBOX] Message received, but it wasn't a clean 'YES'.");
                    }
                    
                    // Mark as read so we don't process it again
                    message.setFlag(Flags.Flag.SEEN, true);                } else {
                    // It's a system email, a ghost, or a newsletter. Mark it read and skip.
                    System.out.println("[INBOX] Skipping unauthorized/malformed email from: " + sender);
                    message.setFlag(Flags.Flag.SEEN, true);
                }
            }
            inbox.close(false);
            store.close();

        } catch (Exception e) {
            System.err.println("[INBOX ERROR] Failed to check email.");
            e.printStackTrace();
        }
        return replies;
    }

    // Helper method to dig through JavaMail's complex MIME structure
    private String getTextFromMessage(Message message) throws MessagingException, IOException {
        String result = "";
        if (message.isMimeType("text/plain")) {
            result = message.getContent().toString();
        } else if (message.isMimeType("multipart/*")) {
            Multipart multipart = (Multipart) message.getContent();
            for (int i = 0; i < multipart.getCount(); i++) {
                BodyPart bodyPart = multipart.getBodyPart(i);
                if (bodyPart.isMimeType("text/plain")) {
                    result = result + "\n" + bodyPart.getContent();
                    break; // Just grab the plain text version to keep it simple
                }
            }
        }
        return result;
    }
    
    public static boolean isApproval(String emailBody) {
        if (emailBody == null) return false;

        // Standardize line endings (Mac/Windows/Linux all do this differently)
        String normalizedBody = emailBody.replace("\r", "");

        String[] lines = normalizedBody.split("\n");

        for (String line : lines) {
            String cleanLine = line.trim();
            
            // Skip any blank lines at the very top of the email
            if (cleanLine.isEmpty()) {
                continue;
            }
            
            // The parser has found the very first line of actual text.
            // If it's "YES", we return true. 
            // If it's anything else (like "Sounds good" or a quoted header), return false.
            return cleanLine.equalsIgnoreCase("YES");
        }
        
        return false;
    }
    
    public String extractCleanReply(String emailBody) {
        if (emailBody == null) return "";
        
        String normalizedBody = emailBody.replace("\r", "");
        String[] lines = normalizedBody.split("\n");
        StringBuilder cleanReply = new StringBuilder();

        for (String line : lines) {
            String trimmed = line.trim();
            
            // The exact moment we hit the quoted history, we stop reading.
            if (trimmed.startsWith("On ") && trimmed.contains("wrote:")) break;
            if (trimmed.startsWith(">")) break;
            if (trimmed.startsWith("---") || trimmed.startsWith("___")) break;

            if (!trimmed.isEmpty()) {
                cleanReply.append(trimmed).append(" ");
            }
        }
        
        return cleanReply.toString().trim();
    }
}