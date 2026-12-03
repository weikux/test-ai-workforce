package com.tw.auction.infrastructure.generator;

import lombok.NoArgsConstructor;
import org.hibernate.HibernateException;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.id.IdentifierGenerator;

import java.io.Serializable;
import java.util.UUID;

public final class AuctionCommissionIdGenerator implements IdentifierGenerator {

    public static String generateId() {
        return UUID.randomUUID().toString();
    }

    public static String generateFailedCustomerReassignInfoId() {
        return "F" + UUID.randomUUID().toString() + System.currentTimeMillis();
    }

    @Override
    public Serializable generate(SharedSessionContractImplementor session, Object object) throws HibernateException {
        return generateId();
    }
}
