package org.example;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CookieTest {
    private final LemonadeStand stand = new LemonadeStand();

    @Test
    void fixedCostEvenAfterUpgradeAndMarketChanges() {
        stand.buyCookies(4);
        stand.upgradeShop();
        stand.lemonMarket().advanceDay();
        stand.buyCookies(4);
        assertEquals(2300, stand.cashCents());
        assertThrows(IllegalArgumentException.class, () -> stand.buyCookies(93));
        assertThrows(IllegalArgumentException.class, () -> stand.buyCookies(-1));
        assertThrows(IllegalArgumentException.class, () -> stand.setCookiePrice(-1));
        assertEquals(8, stand.cookies());
        assertEquals(2300, stand.cashCents());
    }

    @Test
    void combinesRevenueAndClearsLeftovers() {
        stand.buyCookies(10);
        stand.setCookiePrice(50);
        stand.makePitchers(1);
        SalesResult result = stand.sell(100);
        assertEquals(8, result.cupsSold());
        assertEquals(6, result.cookiesSold());
        assertEquals(300, result.cookieRevenueCents());
        assertEquals(1100, result.revenueCents());
        assertEquals(10850, stand.cashCents());
        assertEquals(4, result.cookiesEatenByFamily());
        assertEquals(0, stand.cookies());
        stand.makePitchers(1);
        assertEquals(0, stand.sell(100).cookiesSold());
        assertEquals(50, stand.cookiePriceCents());
    }

    @Test
    void salesRequireLemonadeStockAndAffordableCookies() {
        stand.buyCookies(3);
        assertEquals(3, stand.sell(100).cookiesEatenByFamily());
        stand.buyCookies(3);
        stand.makePitchers(1);
        stand.setCookiePrice(200);
        assertEquals(3, stand.sell(100).cookiesEatenByFamily());
        stand.buyCookies(2);
        stand.makePitchers(1);
        stand.setCookiePrice(25);
        assertEquals(2, stand.sell(100).cookiesSold());
    }
}
