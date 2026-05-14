package com.team21.uber.user.events;

import com.team21.uber.contracts.events.UserDeactivatedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class UserEventPublisher {

    private static final String EXCHANGE    = "user.events";
    private static final String DEACTIVATED = "user.deactivated";

    private final RabbitTemplate rabbitTemplate;

    public UserEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishUserDeactivated(Long userId) {
        rabbitTemplate.convertAndSend(EXCHANGE, DEACTIVATED, new UserDeactivatedEvent(userId));
    }
}