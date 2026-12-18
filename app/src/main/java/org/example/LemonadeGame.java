package org.example;

import java.math.BigDecimal;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class LemonadeGame {
    private final LemonadeStand stand;
    private final Scanner scanner = new Scanner(System.in);
    private final CustomerSource customers;

    public LemonadeGame(LemonadeStand stand, CustomerSource customers) {
        this.stand = stand;
        this.customers = customers;
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Input closed.");
        }
        return scanner.nextLine().trim();
    }

    private int readQuantity(String prompt, int minimum) {
        return readQuantity(prompt, minimum, Integer.MAX_VALUE);
    }

    private int readQuantity(String prompt, int minimum, int maximum) {
        while (true) {
            String input = readLine(prompt);
            try {
                int quantity = Integer.parseInt(input);
                if (quantity >= minimum && quantity <= maximum) {
                    return quantity;
                }
            } catch (NumberFormatException exception) {
                // keep the loop
            }
            System.out.printf("Enter a whole number from %d to %d.%n", minimum, maximum);
        }
    }

    private long readPrice(String prompt) {
        while (true) {
            String input = readLine(prompt);
            if (input.startsWith("$")) {
                input = input.substring(1);
            }
            try {
                BigDecimal dollars = new BigDecimal(input);
                BigDecimal maximum = BigDecimal.valueOf(LemonadeStand.MAX_PRICE_CENTS, 2);
                if (dollars.scale() <= 2 && dollars.compareTo(BigDecimal.ZERO) >= 0
                        && dollars.compareTo(maximum) <= 0) {
                    long cents = dollars.movePointRight(2).longValueExact();
                    if (cents >= 0) {
                        return cents;
                    }
                }
            } catch (NumberFormatException | ArithmeticException exception) {
                // keep the loop
            }
            System.out.printf("Enter a dollar amount from $0.00 to %s with at most two decimal places.%n",
                    money(LemonadeStand.MAX_PRICE_CENTS));
        }
    }

    public static String money(long cents) {
        return "$" + BigDecimal.valueOf(cents, 2).toPlainString();
    }

    public void run() {
        System.out.println("Welcome to My Lemonade Stand!");
        System.out.printf("Free lemonade always sells out. At %s per cup or more, nobody buys lemonade.%n",
                money(LemonadeStand.DEMAND_CUTOFF_CENTS));
        try {
            for (int day = 1; ; day++) {
                stand.payRent();
                System.out.printf("%nDay %d: Paid %s in rent. Cash: %s.%n", day, money(stand.dailyRentCents()),
                        money(stand.cashCents()));
                if (stand.isBankrupt()) {
                    System.out.printf("Game over! You made it to day %d before going bankrupt!%n", day);
                    return;
                }
                if (day > 1) {
                    stand.lemonMarket().advanceDay();
                    stand.sugarMarket().advanceDay();
                }
                showMarketPrice(Ingredient.LEMON, stand.lemonMarket(), day);
                showMarketPrice(Ingredient.SUGAR, stand.sugarMarket(), day);
                System.out.printf("%nDay %d: Preparation Phase%n", day);
                boolean preparing = true;
                while (preparing) {
                    showStatus();
                    int choice = readQuantity("What would you like to do? ", 0, 8);
                    try {
                        switch (choice) {
                            case 0 -> { System.out.println("Thanks for playing!"); return; }
                            case 1 -> purchase();
                            case 2 -> tweakRecipe();
                            case 3 -> {
                                stand.setPrice(readPrice("Price per cup (8 cups per pitcher): $"));
                                System.out.printf("Each cup costs %s.%n", money(stand.priceCents()));
                            }
                            case 4 -> {
                                makePitchers();
                            }
                            case 5 -> { sell(day); preparing = false; }
                            case 6 -> {
                                stand.upgradeShop();
                                System.out.println("Shop upgraded! Your discount and extra traffic start today.");
                            }
                            case 7 -> stand.buyCookies(readQuantity("How many cookies? (0 to cancel) ", 0));
                            case 8 -> {
                                System.out.printf("Only lemonade buyers buy cookies. Demand drops to zero at %s.%n",
                                        money(LemonadeStand.COOKIE_DEMAND_CUTOFF_CENTS));
                                stand.setCookiePrice(readPrice("Selling price per cookie: $"));
                            }
                        }
                    } catch (IllegalArgumentException exception) {
                        System.out.println(exception.getMessage());
                    }
                }
                if (day == Integer.MAX_VALUE) {
                    System.out.println("You reached the maximum number of days. Thanks for playing!");
                    return;
                }
            }
        } catch (NoSuchElementException exception) {
            System.out.println("\nInput closed. Thanks for playing!");
        }
    }

    private void showStatus() {
        System.out.printf("%n~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~%n");
        System.out.printf("Lemons: %d%n", stand.lemons());
        System.out.printf("Sugar (Cups): %d%n", stand.sugar());
        System.out.println("Water (Cups): Infinity");
        System.out.printf("Current Pitchers: %d%n", stand.pitchers());
        System.out.printf("Cash: %s%n", money(stand.cashCents()));
        System.out.printf("Recipe per pitcher: %d lemons, %d sugar, %s cups of water%n",
                stand.recipe().lemons(), stand.recipe().sugar(), stand.recipe().water());
        System.out.printf("Price per cup: %s%n", money(stand.priceCents()));
        System.out.printf("Chocolate chip cookies: %d | Selling price: %s each%n",
                stand.cookies(), money(stand.cookiePriceCents()));
        System.out.printf("%n1. Purchase Ingredients%n2. Tweak the Recipe%n3. Set Lemonade Price%n"
                + "4. Make Pitchers of Lemonade%n5. Move Onto the Selling Phase%n");
        if (stand.isUpgraded()) {
            System.out.printf("Shop upgraded | Rent: %s/day%n", money(stand.dailyRentCents()));
        } else {
            System.out.printf("6. Upgrade Shop (%s once, %d%% off lemons and sugar, %dx customers, "
                            + "%s/day rent starting tomorrow)%n", money(LemonadeStand.UPGRADE_COST_CENTS),
                    LemonadeStand.SHOP_DISCOUNT_PERCENT, LemonadeStand.SHOP_CUSTOMER_MULTIPLIER,
                    money(LemonadeStand.SHOP_RENT_CENTS));
        }
        System.out.printf("7. Buy Chocolate Chip Cookies (%s each, no carryover)%n8. Set Cookie Price%n0. Quit%n",
                money(LemonadeStand.COOKIE_COST_CENTS));
    }

    private void purchase() {
        System.out.printf("Lemons cost %s each. Sugar costs %s per cup.%n",
                money(stand.unitPriceCents(Ingredient.LEMON)), money(stand.unitPriceCents(Ingredient.SUGAR)));
        while (true) {
            int lemons = readQuantity("How many lemons do you want to buy? ", 0);
            int sugar = readQuantity("How many cups of sugar do you want to buy? ", 0);
            try {
                stand.purchase(lemons, sugar);
                System.out.println("Transaction complete!");
                return;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
                System.out.println("Try another order, or enter 0 for both quantities to cancel.");
            }
        }
    }

    private void makePitchers() {
        while (true) {
            int count = readQuantity("How many pitchers do you want to make? (0 to cancel) ", 0);
            if (count == 0) {
                return;
            }
            try {
                stand.makePitchers(count);
                double water = count * stand.recipe().water();
                System.out.printf(
                        "Made %d pitchers using %d lemons, %d cups of sugar, and %s cups of water.%n",
                        count, count * stand.recipe().lemons(), count * stand.recipe().sugar(), water);
                return;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }

    private void tweakRecipe() {
        System.out.println("A lemon adds 0.25 cups; sugar adds 0.5 cups per cup. Water tops up to 8 cups.");
        int lemons = readQuantity("Lemons per pitcher? ", 0);
        int sugar = readQuantity("Cups of sugar per pitcher? ", 0);
        int water = readQuantity("Cups of water per pitcher? ", 0);
        stand.setRecipe(new Recipe(lemons, sugar, water));
        System.out.println("Recipe set! This recipe applies to newly made pitchers.");
    }

    private void sell(int day) {
        SalesResult result = stand.sell(customers.customersToday());
        System.out.printf("%nDay %d: Selling Phase%n", day);
        System.out.printf("%d customers visited. You sold %d cups for %s.%n",
                result.customers(), result.cupsSold(), money(result.revenueCents() - result.cookieRevenueCents()));
        System.out.printf("Cookies sold: %d for %s. Your family ate %d leftover cookies.%n",
                result.cookiesSold(), money(result.cookieRevenueCents()), result.cookiesEatenByFamily());
        System.out.printf("Total sales: %s.%n", money(result.revenueCents()));
        if (stand.priceCents() == 0) {
            System.out.println("Free lemonade! All lemonade was given away.");
        } else {
            showRecipeFeedback();
            if (stand.priceCents() >= LemonadeStand.DEMAND_CUTOFF_CENTS) {
                System.out.println("Your price is too high. Nobody buys lemonade at this price.");
            }
        }
        System.out.printf("Customers without lemonade: %d.%n", result.customers() - result.cupsSold());
        System.out.printf("Discarded lemonade: %d pitchers + %d cups.%n",
                result.wastedCups() / LemonadeStand.CUPS_PER_PITCHER,
                result.wastedCups() % LemonadeStand.CUPS_PER_PITCHER);
        System.out.printf("Cash: %s%n", money(stand.cashCents()));
        System.out.println("Let's try again tomorrow!");
    }

    private void showRecipeFeedback() {
        double multiplier = stand.recipe().customerMultiplier();
        if (multiplier == 0.0) {
            System.out.println("No water! Nobody wants pure lemon juice. Customers: 0.0x.");
        } else if (multiplier == 0.1) {
            System.out.println("It's just water! Refreshing, but not lemonade. Customers: 0.1x.");
        } else if (multiplier == 0.5) {
            System.out.println("No sugar! Some customers enjoy lemon water. Customers: 0.5x.");
        } else if (multiplier == 1.5) {
            System.out.println("Perfect lemonade! Customers: 1.5x.");
        } else if (multiplier == 1.25) {
            System.out.println("Tasty lemonade! Your recipe is close to the ideal. Customers: 1.25x.");
        } else {
            System.out.println("Your recipe is ordinary. Try balancing sugar, lemon juice, and water. Customers: 1.0x.");
        }
    }

    private void showMarketPrice(Ingredient ingredient, IngredientMarket market, int day) {
        if (stand.isUpgraded()) {
            System.out.printf("Your discounted price for %s is %s per %s. ",
                    ingredient.displayName(), money(stand.unitPriceCents(ingredient)), ingredient.unit());
        }
        System.out.printf("Today's market price of %s is %s per %s.",
                ingredient.displayName(), money(market.priceCents()), ingredient.unit());
        if (day == 1) {
            System.out.println(" This is the starting market price.");
        } else if (market.priceCents() == market.previousPriceCents()) {
            System.out.printf(" This is unchanged from yesterday's price of %s.%n",
                    money(market.previousPriceCents()));
        } else {
            String direction = market.priceCents() > market.previousPriceCents() ? "up" : "down";
            System.out.printf(" This is %s from yesterday's price of %s.%n",
                    direction, money(market.previousPriceCents()));
        }
    }
}

