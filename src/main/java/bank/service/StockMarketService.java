package bank.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class StockMarketService {

    public static class StockQuote {
        public final String symbol;
        public final String company;
        public final double marketPrice;

        public StockQuote(String symbol, String company, double marketPrice) {
            this.symbol = symbol;
            this.company = company;
            this.marketPrice = marketPrice;
        }
    }

    private static final List<StockQuote> MARKET_QUOTES = Collections.unmodifiableList(Arrays.asList(
        new StockQuote("RELIANCE", "Reliance Industries", 2934.45),
        new StockQuote("TCS", "Tata Consultancy Services", 3988.10),
        new StockQuote("INFY", "Infosys", 1520.80),
        new StockQuote("HDFCBANK", "HDFC Bank", 1662.25),
        new StockQuote("ICICIBANK", "ICICI Bank", 1189.35),
        new StockQuote("SBIN", "State Bank of India", 842.70),
        new StockQuote("KOTAKBANK", "Kotak Mahindra Bank", 1775.40),
        new StockQuote("AXISBANK", "Axis Bank", 1138.60),
        new StockQuote("ITC", "ITC", 462.15),
        new StockQuote("LT", "Larsen & Toubro", 3670.55),
        new StockQuote("ASIANPAINT", "Asian Paints", 2833.20),
        new StockQuote("HINDUNILVR", "Hindustan Unilever", 2527.30),
        new StockQuote("MARUTI", "Maruti Suzuki", 12842.40),
        new StockQuote("M&M", "Mahindra & Mahindra", 2810.55),
        new StockQuote("TATAMOTORS", "Tata Motors", 1022.15),
        new StockQuote("BAJFINANCE", "Bajaj Finance", 7321.75),
        new StockQuote("BAJAJFINSV", "Bajaj Finserv", 1674.95),
        new StockQuote("HCLTECH", "HCL Technologies", 1588.25),
        new StockQuote("WIPRO", "Wipro", 486.90),
        new StockQuote("SUNPHARMA", "Sun Pharmaceutical", 1768.65),
        new StockQuote("CIPLA", "Cipla", 1524.80),
        new StockQuote("DRREDDY", "Dr Reddy's Laboratories", 6361.15),
        new StockQuote("NESTLEIND", "Nestle India", 2498.35),
        new StockQuote("BRITANNIA", "Britannia Industries", 5177.80),
        new StockQuote("ULTRACEMCO", "UltraTech Cement", 10115.90),
        new StockQuote("ADANIENT", "Adani Enterprises", 3072.50),
        new StockQuote("ADANIPORTS", "Adani Ports", 1428.20),
        new StockQuote("NTPC", "NTPC", 374.30),
        new StockQuote("POWERGRID", "Power Grid Corporation", 317.40),
        new StockQuote("ONGC", "Oil and Natural Gas Corporation", 288.65),
        new StockQuote("COALINDIA", "Coal India", 498.20),
        new StockQuote("TATASTEEL", "Tata Steel", 162.45),
        new StockQuote("JSWSTEEL", "JSW Steel", 911.60),
        new StockQuote("HINDALCO", "Hindalco", 698.25),
        new StockQuote("BHARTIARTL", "Bharti Airtel", 1412.95),
        new StockQuote("INDUSINDBK", "IndusInd Bank", 1439.35),
        new StockQuote("TECHM", "Tech Mahindra", 1406.10),
        new StockQuote("TITAN", "Titan Company", 3691.55),
        new StockQuote("HEROMOTOCO", "Hero MotoCorp", 4698.90),
        new StockQuote("EICHERMOT", "Eicher Motors", 4699.45),
        new StockQuote("GRASIM", "Grasim Industries", 2530.25),
        new StockQuote("APOLLOHOSP", "Apollo Hospitals", 6508.40),
        new StockQuote("BPCL", "Bharat Petroleum", 598.85),
        new StockQuote("SHRIRAMFIN", "Shriram Finance", 2833.70),
        new StockQuote("BAJAJ-AUTO", "Bajaj Auto", 9537.10),
        new StockQuote("TATACONSUM", "Tata Consumer Products", 1110.35),
        new StockQuote("DIVISLAB", "Divi's Laboratories", 4087.65),
        new StockQuote("PIDILITIND", "Pidilite Industries", 2991.20),
        new StockQuote("DLF", "DLF", 873.30),
        new StockQuote("ZOMATO", "Zomato", 194.85)
    ));

    public static List<StockQuote> getAllQuotes() {
        return MARKET_QUOTES;
    }

    public static List<StockQuote> searchQuotes(String query) {
        if (query == null || query.trim().isEmpty()) {
            return MARKET_QUOTES;
        }

        String needle = query.trim().toLowerCase(Locale.ROOT);
        List<StockQuote> filtered = new ArrayList<>();
        for (StockQuote quote : MARKET_QUOTES) {
            if (quote.symbol.toLowerCase(Locale.ROOT).contains(needle)
                || quote.company.toLowerCase(Locale.ROOT).contains(needle)) {
                filtered.add(quote);
            }
        }
        return filtered;
    }

    public static StockQuote findBySymbol(String symbol) {
        if (symbol == null) {
            return null;
        }
        String normalized = symbol.trim().toUpperCase(Locale.ROOT);
        for (StockQuote quote : MARKET_QUOTES) {
            if (quote.symbol.equalsIgnoreCase(normalized)) {
                return quote;
            }
        }
        return null;
    }
}
