package com.graintransport.scaleweighing.stabilization;

public enum ScaleState {
    /** No truck present; ready to detect the arrival of a new one. */
    WAITING_TRUCK,
    /** Truck present, readings accumulating until stabilization. */
    ACCUMULATING,
    /** Already stabilized and persisted for the current truck; waiting for it to leave the scale. */
    STABILIZED_PENDING_RESET
}
