package com.team21.uber.ride.events;


public interface EntityObserver {
    void onEvent(String eventType, Object payload);
}