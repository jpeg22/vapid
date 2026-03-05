package com.vapid.service;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;

public class TwilioService {

    // Temporarily hardcode these for testing
    public static final String ACCOUNT_SID = null;
    public static final String AUTH_TOKEN = null;
    public static final String FROM_NUMBER = null;

    public TwilioService() {
        Twilio.init(ACCOUNT_SID, AUTH_TOKEN);
    }

    public void sendText(String targetPhoneNumber, String messageBody) {
        try {
            Message message = Message.creator(
                    new PhoneNumber(targetPhoneNumber),
                    new PhoneNumber(FROM_NUMBER),
                    messageBody
            ).create();
            System.out.println("[TWILIO] Successfully sent SMS. SID: " + message.getSid());
        } catch (Exception e) {
            System.err.println("[TWILIO ERROR] Failed to send SMS. " + e.getMessage());
        }
    }
}