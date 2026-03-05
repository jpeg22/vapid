package com.vapid.config;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.impl.StdSchedulerFactory;

public class AppInitializer implements ServletContextListener {

    private Scheduler scheduler;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        System.out.println("=== Vapid Agent Booting Up ===");
        
        try {
            scheduler = StdSchedulerFactory.getDefaultScheduler();
            scheduler.start();
            System.out.println("=== Quartz Scheduler Online ===");

            // 1. Define the Job
            org.quartz.JobDetail job = org.quartz.JobBuilder.newJob(com.vapid.scheduler.VapidAgentJob.class)
                .withIdentity("vapidDailyJob", "vapidGroup")
                .build();

            // 2. Define the Trigger (For testing, run every 15 seconds)
            org.quartz.Trigger trigger = org.quartz.TriggerBuilder.newTrigger()
                .withIdentity("vapidTrigger", "vapidGroup")
                .startNow()
                .withSchedule(org.quartz.SimpleScheduleBuilder.simpleSchedule()
                    .withIntervalInMinutes(240) // keep low for testing, randomize to 24~
                    .repeatForever())
                .build();

            // 3. Hand them to the Scheduler
            scheduler.scheduleJob(job, trigger);
            System.out.println("=== Vapid Tantrum Job Scheduled! ===");

            // --- INBOX LISTENER JOB ---
            org.quartz.JobDetail inboxJob = org.quartz.JobBuilder.newJob(com.vapid.scheduler.VapidInboxJob.class)
                .withIdentity("vapidInboxJob", "vapidGroup")
                .build();

            org.quartz.Trigger inboxTrigger = org.quartz.TriggerBuilder.newTrigger()
                .withIdentity("vapidInboxTrigger", "vapidGroup")
                .startNow()
                .withSchedule(org.quartz.SimpleScheduleBuilder.simpleSchedule()
                    .withIntervalInMinutes(1) // Check email every 60 seconds
                    .repeatForever())
                .build();

            scheduler.scheduleJob(inboxJob, inboxTrigger);
            System.out.println("=== Inbox Listener Scheduled! ===");
            
        } catch (SchedulerException e) {
            System.err.println("Fatal Error: Could not start Quartz Scheduler");
            e.printStackTrace();
        }
    }
    
    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        System.out.println("=== Vapid Agent Shutting Down ===");
        
        try {
            if (scheduler != null && !scheduler.isShutdown()) {
                // The 'true' parameter tells Quartz to wait for currently executing jobs to finish
                // before pulling the plug. This prevents Vapid from getting cut off mid-insult.
                scheduler.shutdown(true);
                System.out.println("=== Quartz Scheduler Offline ===");
            }
        } catch (SchedulerException e) {
            System.err.println("Error shutting down Quartz Scheduler");
            e.printStackTrace();
        }
    }
}