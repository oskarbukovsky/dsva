package cz.ok1job.cvut.proj.utils;

public final class CloseHook extends Thread {
    /**
     * Called when the JVM shuts down. Logs an exit message.
     */
    @Override
    public void run() {
        LOG.close("App exited");
    }
}
