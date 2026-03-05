
package com.vapid.scheduler;

import com.vapid.config.ConfigLoader;
import com.vapid.service.EmailService;
import com.vapid.service.GeminiService;
import com.vapid.service.StateService;
import com.vapid.service.TwilioService;

import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import java.util.Date;

public class VapidAgentJob implements Job {

    private final GeminiService geminiService = new GeminiService();
    private final EmailService emailService = new EmailService();
    private final StateService stateService = new StateService();
    
    private final String TARGET_PHONE = ConfigLoader.get("admin.phone"); 
    private final String TARGET_EMAIL = ConfigLoader.get("admin.email");

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        System.out.println("[VAPID AGENT] Waking up at " + new Date());
        System.out.println("[VAPID AGENT] Ugh, is it time to text them already?");
        
        try {
	         // 1. Pick a random crisis from the 1000-line text file
	         String randomEvent = dev.vapid.util.CrisisLoader.getRandomCrisis();
	         String currentContext = "Current Time: " + new java.util.Date() + 
	                                 ". Recent Event: " + randomEvent + 
	                                 ". Start complaining about the event and propose a massively " +
	                                 "over-engineered technical solution to fix your vibes.";
	
            // 2. Ask Gemini
            String response = geminiService.askVapid(currentContext);
            
            System.out.println("\n--- VAPID'S RESPONSE ---");
            System.out.println(response);
            System.out.println("------------------------\n");
            
            stateService.saveProposal(response);
            System.out.println("[VAPID AGENT] Stored proposal for potential approval.");
            
            // 3. Routing Logic (SMS vs Email)
            // If the response is massive, email it. Otherwise, text it.
            //Uncomment these when you add your API keys!
            //if (response.length() > 300) {
                System.out.println("[VAPID AGENT] Artifact is too big for SMS. Emailing it.");
                emailService.sendArtifact(TARGET_EMAIL, "Vapid's Latest Masterpiece", response);
            //} else {
            //    System.out.println("[VAPID AGENT] Sending SMS...");
            //    twilioService.sendText(TARGET_PHONE, response);
            //}
            
            
        } catch (Exception e) {
            System.out.println("[VAPID AGENT] Failed to generate thought. Ugh, the network is being so toxic right now.");
            e.printStackTrace();
        }
    }
}