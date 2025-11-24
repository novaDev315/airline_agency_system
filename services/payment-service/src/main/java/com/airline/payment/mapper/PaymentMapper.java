package com.airline.payment.mapper;

import com.airline.payment.dto.PaymentResponse;
import com.airline.payment.entity.Payment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper for Payment entity to DTO conversions
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface PaymentMapper {

    /**
     * Convert Payment entity to PaymentResponse DTO
     * Excludes sensitive information that should not be exposed
     */
    @Mapping(target = "clientSecret", ignore = true)
    @Mapping(target = "requiresAction", ignore = true)
    PaymentResponse toPaymentResponse(Payment payment);

    /**
     * Convert Payment entity to PaymentResponse with additional Stripe info
     */
    default PaymentResponse toPaymentResponseWithStripeInfo(Payment payment, String clientSecret, boolean requiresAction) {
        PaymentResponse response = toPaymentResponse(payment);
        response.setClientSecret(clientSecret);
        response.setRequiresAction(requiresAction);
        return response;
    }
}
