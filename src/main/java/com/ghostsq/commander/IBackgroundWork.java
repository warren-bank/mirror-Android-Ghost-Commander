package com.ghostsq.commander;

import com.ghostsq.commander.adapters.Engine;

/**
 * Service interface for managing background work tasks
 * <p>
 * This interface defines the contract for starting and stopping asynchronous,
 * background file operations (represented by {@link Engine} tasks such as copy,
 * move, delete, archive extraction, etc.) executed via a persistent or foreground service.
 * </p>
 */
public interface IBackgroundWork {

    /**
     * Starts and executes a background task engine.
     * <p>
     * <b>When to call:</b><br>
     * Call this method whenever a long-running file operation or background task needs to be executed
     * asynchronously off the main UI thread. Typically invoked by {@code FileCommander.startEngine(Engine)}.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>User initiates an action (e.g., copying files from one directory to another).</li>
     *   <li>An {@link Engine} instance (e.g., {@code CopyEngine}) configured with source and target paths is created.</li>
     *   <li>The UI controller calls {@code startEngine(engine)}, which invokes {@code background_work.start(engine)}.</li>
     *   <li>The background service attaches its worker {@link android.os.Handler} to the engine and starts the engine thread.</li>
     *   <li>The engine runs in the background and sends progress/status messages back to the {@link Commander} host.</li>
     * </ol>
     * </p>
     *
     * @param engine The {@link Engine} instance representing the operation to run asynchronously.
     */
    public void    start( Engine engine );

    /**
     * Stops and cancels a running background engine identified by its task ID.
     * <p>
     * <b>When to call:</b><br>
     * Call this method when a running background operation needs to be aborted or canceled by the user
     * or when cleaning up a terminated task. Typically invoked by {@code FileCommander.stopEngine(long)}.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>User clicks "Cancel" on an ongoing background operation's progress dialog or notification.</li>
     *   <li>The task's unique ID {@code task_id} is passed to {@code stopEngine(task_id)}.</li>
     *   <li>The background service locates the corresponding running engine by ID and signals it to interrupt/stop execution.</li>
     *   <li>The engine releases resources and terminates gracefully.</li>
     * </ol>
     * </p>
     *
     * @param task_id Unique identifier of the engine task to stop.
     * @return {@code true} if the engine was successfully stopped or scheduled for removal; {@code false} otherwise.
     */
    public boolean stopEngine( long task_id );
    
    /**
     * Binder interface for binding client components (e.g., {@link FileCommander}) to the background service.
     */
    public interface IBackgroundWorkBinder {

        /**
         * Initializes the background work service with a {@link Commander} instance.
         * <p>
         * <b>When to call:</b><br>
         * Call this method immediately after binding to the background work service within
         * {@code android.content.ServiceConnection.onServiceConnected(ComponentName, IBinder)}.
         * </p>
         * <p>
         * <b>Workflow Example:</b>
         * <ol>
         *   <li>The activity calls {@code bindService()} to bind to the {@code BackgroundWork} service.</li>
         *   <li>Android triggers the {@code onServiceConnected} callback passing the {@link android.os.IBinder} object.</li>
         *   <li>The activity casts the binder to {@link IBackgroundWorkBinder} and calls {@code init(this)}.</li>
         *   <li>The service connects its internal handler to the provided {@link Commander} host for UI notifications
         *       and returns an {@link IBackgroundWork} instance for subsequent operations.</li>
         * </ol>
         * </p>
         *
         * @param c The {@link Commander} UI host instance that will receive progress and status updates.
         * @return An {@link IBackgroundWork} reference to perform background operation controls.
         */
        public IBackgroundWork init( Commander c );
    }
}
