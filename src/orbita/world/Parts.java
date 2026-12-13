package orbita.world;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Parts {
    public static final Part POD = new Part("pod", "Кабина «Искра»",
            "Командный модуль с местом пилота. Ставится в самом верху ракеты.",
            Part.Kind.POD, 850, 0, 0, 0, 0.20, 0, 1.8, 0.70,
            new Vector3f(0.86f, 0.87f, 0.88f));

    public static final Part CHUTE = new Part("chute", "Парашют «Купол»",
            "Тормозной купол. Раскрывается автоматически в атмосфере ниже 2,5 км.",
            Part.Kind.CHUTE, 70, 0, 0, 0, 0.08, 0, 0.6, 0.45,
            new Vector3f(0.95f, 0.78f, 0.35f));

    public static final Part HEATSHIELD = new Part("heatshield", "Теплозащитный экран",
            "Абляционный экран под кабиной. Снижает нагрев при входе в атмосферу.",
            Part.Kind.HEATSHIELD, 140, 0, 0, 0, 0.30, 0, 0.22, 0.78,
            new Vector3f(0.52f, 0.38f, 0.24f));

    public static final Part TANK_S = new Part("tank_s", "Бак «Малый»",
            "900 кг топлива. Лёгкий бак для верхней ступени.",
            Part.Kind.TANK, 180, 900, 0, 0, 0.25, 0, 1.8, 0.625,
            new Vector3f(0.88f, 0.87f, 0.82f));

    public static final Part TANK_M = new Part("tank_m", "Бак «Средний»",
            "1800 кг топлива. Основной бак первой ступени.",
            Part.Kind.TANK, 360, 1800, 0, 0, 0.30, 0, 3.6, 0.625,
            new Vector3f(0.90f, 0.89f, 0.84f));

    public static final Part TANK_L = new Part("tank_l", "Бак «Большой»",
            "3600 кг топлива. Тяжёлый бак для дальних миссий.",
            Part.Kind.TANK, 700, 3600, 0, 0, 0.45, 0, 6.0, 0.625,
            new Vector3f(0.86f, 0.84f, 0.80f));

    public static final Part ENGINE_S = new Part("engine_s", "Двигатель «Воробей»",
            "45 кН, удельный импульс 345 с. Отлично работает в вакууме.",
            Part.Kind.ENGINE, 350, 0, 45_000, 345, 0.22, 0, 1.25, 0.55,
            new Vector3f(0.38f, 0.40f, 0.43f));

    public static final Part ENGINE_M = new Part("engine_m", "Двигатель «Молот»",
            "215 кН, удельный импульс 292 с. Тягач для старта с Земли.",
            Part.Kind.ENGINE, 1200, 0, 215_000, 292, 0.30, 0, 2.0, 0.72,
            new Vector3f(0.30f, 0.32f, 0.35f));

    public static final Part ENGINE_L = new Part("engine_l", "Двигатель «Атлас»",
            "420 кН, удельный импульс 305 с. Тяжёлый двигатель для больших носителей.",
            Part.Kind.ENGINE, 2400, 0, 420_000, 305, 0.42, 0, 2.6, 0.85,
            new Vector3f(0.26f, 0.28f, 0.30f));

    public static final Part ION = new Part("ion", "Ионный двигатель «Фотон»",
            "4 кН, удельный импульс 4200 с. Медленно, но очень экономично разгоняет в вакууме.",
            Part.Kind.ION, 220, 0, 4_000, 4200, 0.18, 0, 1.1, 0.50,
            new Vector3f(0.30f, 0.55f, 0.92f));

    public static final Part BATTERY = new Part("battery", "Аккумулятор «Заря»",
            "Буферный накопитель энергии для ионного двигателя и систем.",
            Part.Kind.BATTERY, 180, 0, 0, 0, 0.12, 0, 0.8, 0.62,
            new Vector3f(0.18f, 0.24f, 0.34f));

    public static final Part SOLAR = new Part("solar", "Солнечные панели",
            "Раскладные панели. Дают энергию в освещённой части орбиты.",
            Part.Kind.SOLAR, 140, 0, 0, 0, 0.35, 0, 0.35, 1.60,
            new Vector3f(0.18f, 0.34f, 0.62f));

    public static final Part ANTENNA = new Part("antenna", "Антенна «Связь»",
            "Остронаправленная антенна для связи с Землёй.",
            Part.Kind.ANTENNA, 60, 0, 0, 0, 0.10, 0, 0.9, 0.45,
            new Vector3f(0.74f, 0.78f, 0.82f));

    public static final Part AI = new Part("ai", "ИИ-блок «Навигатор»",
            "Бортовой вычислитель. Следит за устойчивостью и помогает экипажу.",
            Part.Kind.AI, 90, 0, 0, 0, 0.10, 0, 0.5, 0.50,
            new Vector3f(0.22f, 0.32f, 0.26f));

    public static final Part RCS = new Part("rcs", "РСУ «Маневр»",
            "Реактивная система управления. Ускоряет стабилизацию и повороты.",
            Part.Kind.RCS, 80, 0, 0, 0, 0.12, 0.2, 0.45, 0.70,
            new Vector3f(0.55f, 0.58f, 0.62f));

    public static final Part DOCK = new Part("dock", "Стыковочный модуль",
            "Пассивный стыковочный узел для сборки кораблей на орбите.",
            Part.Kind.DOCK, 150, 0, 0, 0, 0.14, 0, 0.5, 0.70,
            new Vector3f(0.72f, 0.62f, 0.34f));

    public static final Part BOOSTER = new Part("booster", "Боковой ускоритель",
            "Пара или четвёрка боковых ускорителей. Добавляет тягу и топливо первой ступени.",
            Part.Kind.BOOSTER, 220, 900, 120_000, 280, 0.28, 0.2, 4.0, 0.50,
            new Vector3f(0.86f, 0.45f, 0.18f));

    public static final Part FAIRING = new Part("fairing", "Обтекатель",
            "Защитный кожух полезной нагрузки. Снижает сопротивление и закрывает кабину.",
            Part.Kind.FAIRING, 180, 0, 0, 0, 0.40, 0, 2.4, 0.90,
            new Vector3f(0.82f, 0.84f, 0.86f));

    public static final Part DECOUPLER = new Part("decoupler", "Разделитель ступеней",
            "Пиротехнический разделитель. Отделяет отработанную ступень.",
            Part.Kind.DECOUPLER, 90, 0, 0, 0, 0.10, 0, 0.4, 0.64,
            new Vector3f(0.92f, 0.60f, 0.18f));

    public static final Part FINS = new Part("fins", "Стабилизаторы",
            "Аэродинамические гребни. Успокаивают ракету в атмосфере. Ставятся над двигателем.",
            Part.Kind.FINS, 85, 0, 0, 0, 0.25, 0.7, 0.7, 0.95,
            new Vector3f(0.55f, 0.57f, 0.60f));

    public static final Part LEGS = new Part("legs", "Посадочные опоры",
            "Четыре стойки. Помогают сесть на грунт и смягчить удар. Ставятся над двигателем.",
            Part.Kind.LEGS, 120, 0, 0, 0, 0.15, 0, 0.6, 0.98,
            new Vector3f(0.45f, 0.47f, 0.50f));

    public static final List<Part> ALL = new ArrayList<>();
    private static final Map<String, Part> BY_ID = new LinkedHashMap<>();

    static {
        ALL.add(POD);
        ALL.add(CHUTE);
        ALL.add(HEATSHIELD);
        ALL.add(FAIRING);
        ALL.add(TANK_S);
        ALL.add(TANK_M);
        ALL.add(TANK_L);
        ALL.add(ENGINE_S);
        ALL.add(ENGINE_M);
        ALL.add(ENGINE_L);
        ALL.add(ION);
        ALL.add(BATTERY);
        ALL.add(SOLAR);
        ALL.add(ANTENNA);
        ALL.add(AI);
        ALL.add(RCS);
        ALL.add(DOCK);
        ALL.add(BOOSTER);
        ALL.add(DECOUPLER);
        ALL.add(FINS);
        ALL.add(LEGS);
        for (Part p : ALL) BY_ID.put(p.id, p);
    }

    private Parts() {
    }

    public static Part byId(String id) {
        return BY_ID.get(id);
    }
}
