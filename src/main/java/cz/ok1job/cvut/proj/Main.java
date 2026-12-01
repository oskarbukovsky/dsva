package cz.ok1job.cvut.proj;

import cz.ok1job.cvut.proj.utils.CloseHook;
import cz.ok1job.cvut.proj.utils.LOG;
import cz.ok1job.cvut.proj.utils.Utils;
import cz.ok1job.cvut.proj.utils.network.NetworkDelay;

public class Main {
    public static void main(String[] args) {
        // NetworkDelay.setRange(100, 1000);
        NetworkDelay.setRange(0, 0);
        LOG.setArchive(LOG.ArchiveExtension.ZIP);

        LOG.info("Starting program...");
        LOG.debug("Program DIR: " + System.getProperty("user.dir"));
        Runtime.getRuntime().addShutdownHook(new CloseHook());

        try {
            App app = new App();
            app.start();

        } catch (Throwable e) {
            LOG.error("Unexpected error", e, true);
        } finally {
            Utils.CloseApp();
        }
    }
}