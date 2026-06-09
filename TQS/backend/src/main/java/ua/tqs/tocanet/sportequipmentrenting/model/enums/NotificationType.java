package ua.tqs.tocanet.sportequipmentrenting.model.enums;

public enum NotificationType {

    // Notificações para OWNER
    BOOKING_CREATED_FOR_OWNER,       // um user fez um booking no meu equipamento
    BOOKING_CANCELLED_FOR_OWNER,     // um user cancelou um booking no meu equipamento
    BOOKING_FEEDBACK_FOR_OWNER,      // um user deixou feedback no meu equipamento

    // Notificações para USER
    BOOKING_STATUS_CHANGED_FOR_USER, // booking aprovado / recusado
    EQUIPMENT_EDITED_WITH_ACTIVE_BOOKING_FOR_USER, // equipamento editado enquanto tenho um booking ativo
    BOOKING_CANCELLED_NO_PAYMENT_FOR_USER // booking cancelado por falta de pagamento
}
