package com.skyblockexp.ezlifesteal.model;

import java.util.List;

/**
 * One purchasable shop slot, as configured in {@code shop.yml}. The shop keeps these on the server side, so nothing
 * about a purchase is ever read from the clicked item.
 *
 * @param heartId  heart voucher to hand out
 * @param price    money charged
 * @param quantity number of vouchers
 * @param commands console commands to run after the purchase
 */
public record ShopOffer(String heartId, double price, int quantity, List<String> commands) {
    public ShopOffer {
        commands = commands == null ? List.of() : List.copyOf(commands);
    }
}
