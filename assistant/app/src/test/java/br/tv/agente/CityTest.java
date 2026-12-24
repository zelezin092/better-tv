package br.tv.agente;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CityTest {
    private final City recife = new City("Recife", "Pernambuco, Brasil");

    @Test public void saysWhereThePersonIs() {
        for (String s : new String[] {"notícias da minha cidade", "notícias daqui", "o que tem para fazer na cidade", "farmácia perto de mim",
                "tem cinema por aqui", "Notícias da cidade", "news in my city", "restaurants near me", "noticias de mi ciudad", "actualités de ma ville",
                "was ist los in meiner Stadt", "notizie della mia città"}) assertTrue(s, City.here(s));
        for (String s : new String[] {"notícias da cidade de Olinda", "me avisa daqui a 5 minutos", "notícias do Brasil", "capital do Peru",
                "qual a maior cidade do mundo", "history of the city"}) assertFalse(s, City.here(s));
    }

    @Test public void searchesWithTheCity() {
        assertEquals("notícias Recife Pernambuco", recife.in("notícias da minha cidade"));
        assertEquals("notícias Recife Pernambuco", recife.in("notícias daqui"));
        assertEquals("restaurants Recife Pernambuco", recife.in("restaurants near me"));
        assertEquals("notícias da cidade de Olinda", recife.in("notícias da cidade de Olinda"));
        assertEquals("São Paulo", new City("São Paulo", "São Paulo, Brasil").search());
        assertEquals("Recife", new City("Recife", "").search());
        assertEquals("a $1 b", new City("$1", "").in("a perto de mim b"));
    }

    @Test public void theWeatherAnswersItsOwnQuestions() {
        assertTrue(Search.local("qual a melhor pizzaria perto de mim"));
        assertFalse(Search.local("vai chover na minha cidade"));
        assertFalse(Search.local("qual a capital do Peru"));
    }

    @Test public void keepsTheNameToOnePlainLine() {
        assertEquals("Recife", new City(" Recife\n", null).toString());
        assertEquals("a  b", new City("a][b", "").name);
        assertEquals(80, new City(new String(new char[300]).replace('\0', 'x'), "").name.length());
        assertEquals("Recife, Pernambuco, Brasil", recife.toString());
    }

    @Test public void localNewsComeFromTheCitysOwnCountry() {
        java.util.List<String> away = Painel.editions("CA");
        assertEquals("hl=" + L.code() + "&gl=CA&ceid=CA:" + L.code(), away.get(0));
        assertEquals("gl=CA", away.get(1));
        assertEquals(java.util.List.of(L.news()), Painel.editions(""));
        assertEquals(java.util.List.of(L.news()), Painel.editions(L.country()));
        assertEquals("CA", new City("Toronto", "Ontario, Canada", "ca").country);
        assertEquals("", new City("Toronto", "", "x&hl=1").country);
        assertEquals("", new City("Toronto", "", null).country);
    }

    @Test public void knowsTheCountry() {
        assertEquals("BR", recife.country);
        assertEquals("CA", new City("Toronto", "Ontário, Canadá").country);
        assertEquals("CA", new City("Toronto", "Ontario, Canada").country);
        assertEquals("", new City("Atlantis", "Nowhere").country);
        java.util.Locale us = java.util.Locale.US;
        assertEquals("BR", City.country(recife, us));
        assertEquals("US", City.country(null, us));
        assertEquals("US", City.country(new City("Atlantis", ""), us));
        assertEquals("BR", City.country(null, new java.util.Locale("pt")));
    }

    @Test public void moneyOfEachCountry() {
        assertEquals("CAD", Painel.currency("CA"));
        assertEquals("EUR", Painel.currency("DE"));
        assertEquals("USD", Painel.currency("zz9"));
        assertEquals("USD", Painel.currency("AQ"));
        assertEquals("Dólar americano a CA$ 1,43|−0,2% no dia · Euro a CA$ 1,54", String.join("|", Painel.money("CAD", 1.434, -.18, 1.536)));
        assertEquals("Euro a US$ 1,07|Libra a US$ 1,28", String.join("|", Painel.money("USD", 1.0703, Double.NaN, 1.2793)));
        assertEquals("Dólar americano a € 0,93|+0,1% no dia · Libra a € 1,20", String.join("|", Painel.money("EUR", .934, .1, 1.195)));
        assertTrue(Painel.money("IDR", 18433.2, .1, 19700)[0].endsWith("18.433"));
    }

    @Test public void holidaysForTheWholeCountry() throws Exception {
        String json = "[{\"date\":\"2027-02-15\",\"localName\":\"Family Day\",\"name\":\"Family Day\",\"global\":false,\"counties\":[\"CA-ON\"],\"types\":[\"Public\"]},"
                + "{\"date\":\"2027-07-01\",\"localName\":\"Canada Day\",\"name\":\"Canada Day\",\"global\":true,\"counties\":null,\"types\":[\"Public\"]},"
                + "{\"date\":\"2027-09-30\",\"localName\":\"X\",\"name\":\"X\",\"global\":true,\"counties\":null,\"types\":[\"Bank\"]},"
                + "{\"date\":\"2027-12-25\",\"localName\":\"Christmas Day\",\"name\":\"Christmas Day\",\"global\":true,\"counties\":null,\"types\":[\"Public\"]}]";
        assertEquals("{2027-07-01=Canada Day, 2027-12-25=Natal}", Painel.holidays(json, "CA").toString());
        String boxing = "[{\"date\":\"2027-12-27\",\"localName\":\"Boxing Day\",\"name\":\"St. Stephen's Day\",\"global\":true,\"types\":[\"Public\"]}]";
        assertEquals("{2027-12-27=Boxing Day}", Painel.holidays(boxing, "GB").toString());
        assertEquals("Natal em 2 dias", Painel.holidays("BR", java.time.LocalDate.of(2026, 12, 23)).get(0)[0]);
    }
}
