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
}
