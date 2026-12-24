package br.tv.agente;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;

/** "Canal da sorte": which made-up channel comes up, by the hour of the day. */
final class Luck {
    static final String TOOL = "canal_da_sorte";
    static final int REMEMBERED = 10;
    private static final Pattern ASKED = Pattern.compile("(?:(?:abre|abra|abrir|coloca|coloque|bota|bote|poe|liga|ligue|quero|vai pro|vai para) )?(?:(?:o|no|um) )?canal da sorte"
            + "|me (?:surpreende|surpreenda)(?: ai)?");

    /** Name on screen and what is searched for. Morning, afternoon, evening and night. */
    static final String[][][] THEMES = {{
            {"Café coado", "como fazer café coado perfeito"}, {"Pão de casa", "receita de pão caseiro fácil"}, {"Alongamento", "alongamento matinal 10 minutos"},
            {"Pássaros do Brasil", "pássaros do brasil documentário"}, {"Feira livre", "feira livre nordeste mercado"}, {"Horta em casa", "como fazer horta em casa"},
            {"Bossa da manhã", "bossa nova para manhã"}, {"Desenho clássico", "desenhos animados clássicos infantil"}, {"Trilha na mata", "trilha mata atlântica 4k"},
            {"Yoga leve", "yoga para iniciantes manhã"}, {"Tapioca", "receita de tapioca recheada"}, {"Praias ao nascer do sol", "nascer do sol praia nordeste 4k"},
            {"Chorinho", "chorinho brasileiro instrumental"}, {"Curiosidades", "curiosidades sobre animais"}, {"Bicicleta pela cidade", "passeio de bicicleta cidade 4k"}}, {
            {"Como é feito", "como é feito fábrica documentário"}, {"Bolo da tarde", "receita de bolo simples"}, {"Mágica explicada", "truques de mágica fáceis"},
            {"Ciência em casa", "experimentos de ciência em casa"}, {"Trens do mundo", "viagem de trem cabine 4k"}, {"Origami", "origami fácil passo a passo"},
            {"Cidades históricas", "olinda ouro preto cidades históricas"}, {"Fundo do mar", "fundo do mar recifes de corais 4k"}, {"Futebol arte", "gols mais bonitos do futebol brasileiro"},
            {"Marcenaria", "projetos de marcenaria"}, {"Instrumentos raros", "instrumentos musicais raros"}, {"Aviões", "decolagem cabine de avião"},
            {"Dominó gigante", "efeito dominó gigante"}, {"Bichos fofos", "filhotes fofos animais"}, {"Pintura rápida", "pintura de paisagem passo a passo"}}, {
            {"Frevo", "frevo pernambuco orquestra"}, {"Forró pé de serra", "forró pé de serra ao vivo"}, {"Shows acústicos", "show acústico mpb ao vivo"},
            {"Massa fresca", "receita de massa fresca italiana"}, {"Planetas", "documentário planetas sistema solar"}, {"Viagem ao Japão", "caminhada em tóquio à noite 4k"},
            {"Humor leve", "humor brasileiro família"}, {"Corridas de drone", "corrida de drones fpv"}, {"Circo", "apresentação de circo acrobacias"},
            {"Selva", "documentário amazônia vida selvagem"}, {"Clássicos do samba", "samba de raiz ao vivo"}, {"Arquitetura", "casas incríveis arquitetura"},
            {"Maracatu", "maracatu nação pernambuco"}, {"Churrasco", "receitas de churrasco"}, {"Grandes invenções", "história das grandes invenções"}}, {
            {"Chuva na janela", "som de chuva na janela para dormir"}, {"Lareira", "lareira acesa 4k"}, {"Céu estrelado", "céu estrelado timelapse 4k"},
            {"Piano calmo", "piano calmo para relaxar"}, {"Ondas", "som das ondas do mar à noite"}, {"Aquário", "aquário relaxante 4k"},
            {"Aurora boreal", "aurora boreal tempo real 4k"}, {"Jazz da madrugada", "jazz suave noite"}, {"Trem noturno", "viagem de trem à noite chuva"},
            {"Lo-fi", "lofi para relaxar"}, {"Floresta à noite", "sons da floresta à noite"}, {"Estação espacial", "terra vista da estação espacial"},
            {"Violão", "violão instrumental calmo"}, {"Água-viva", "águas-vivas relaxante 4k"}, {"Neve", "neve caindo floresta 4k"}}};

    static final class Channel {
        final int number;
        final String name, search;

        Channel(int number, String name, String search) {
            this.number = number;
            this.name = name;
            this.search = search;
        }
    }

    private Luck() { }

    static Shortcuts.Command asked(String s) {
        return ASKED.matcher(s).matches() ? new Shortcuts.Command(TOOL, Map.of(), "Procurando um canal.") : null;
    }

    static int part(int hour) { return hour < 5 || hour >= 23 ? 3 : hour < 12 ? 0 : hour < 18 ? 1 : 2; }

    /** recent holds the last numbers, the newest at the end; the new one is added to it. */
    static Channel pick(int hour, List<Integer> recent, Random random) {
        int part = part(hour);
        List<String> its = L.channels();   // one line for both the name and the search, in the same order as here
        List<Channel> free = new ArrayList<>();
        for (int i = 0; i < THEMES[part].length; i++) {
            int number = 2 + part * THEMES[part].length + i;
            if (!recent.contains(number)) free.add(its.size() < number - 1 ? new Channel(number, THEMES[part][i][0], THEMES[part][i][1])
                    : new Channel(number, its.get(number - 2), its.get(number - 2)));
        }
        Channel c = free.get(random.nextInt(free.size()));
        recent.add(c.number);
        while (recent.size() > REMEMBERED) recent.remove(0);
        return c;
    }

    /** "3,17,40" as saved; anything else in it is left out. */
    static List<Integer> recent(String saved) {
        List<Integer> out = new ArrayList<>();
        for (String s : saved.split(",")) if (s.matches("\\d{1,3}")) out.add(Integer.parseInt(s));
        while (out.size() > REMEMBERED) out.remove(0);
        return out;
    }
}
