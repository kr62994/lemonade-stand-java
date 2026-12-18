package org.example;

public record SalesResult(int customers, int cupsSold, long revenueCents, int wastedCups,
                          int cookiesSold, long cookieRevenueCents, int cookiesEatenByFamily) { }
