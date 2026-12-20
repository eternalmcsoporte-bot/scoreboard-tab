package space.common;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Textos con colores: acepta &c, &#RRGGBB y MiniMessage (<red>, <gradient:…>) a la vez. */
public final class Text {
    private Text() {}

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Pattern HEX = Pattern.compile("&#([0-9a-fA-F]{6})");
    private static final Pattern CODE = Pattern.compile("&([0-9a-fk-orA-FK-OR])");
    private static final Map<Character, String> TAGS = Map.ofEntries(
            Map.entry('0', "<reset><black>"), Map.entry('1', "<reset><dark_blue>"), Map.entry('2', "<reset><dark_green>"),
            Map.entry('3', "<reset><dark_aqua>"), Map.entry('4', "<reset><dark_red>"), Map.entry('5', "<reset><dark_purple>"),
            Map.entry('6', "<reset><gold>"), Map.entry('7', "<reset><gray>"), Map.entry('8', "<reset><dark_gray>"),
            Map.entry('9', "<reset><blue>"), Map.entry('a', "<reset><green>"), Map.entry('b', "<reset><aqua>"),
            Map.entry('c', "<reset><red>"), Map.entry('d', "<reset><light_purple>"), Map.entry('e', "<reset><yellow>"),
            Map.entry('f', "<reset><white>"), Map.entry('k', "<obfuscated>"), Map.entry('l', "<bold>"),
            Map.entry('m', "<strikethrough>"), Map.entry('n', "<underlined>"), Map.entry('o', "<italic>"),
            Map.entry('r', "<reset>"));

    /** Convierte &-códigos a etiquetas MiniMessage (deja intactas las que ya son MiniMessage). */
    public static String legacyToMini(String s) {
        if (s == null || s.isEmpty()) return "";
        s = HEX.matcher(s).replaceAll("<reset><#$1>");
        Matcher m = CODE.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String tag = TAGS.get(Character.toLowerCase(m.group(1).charAt(0)));
            m.appendReplacement(sb, Matcher.quoteReplacement(tag == null ? m.group() : tag));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    public static Component parse(String s, TagResolver... resolvers) {
        return MM.deserialize(legacyToMini(s), resolvers);
    }

    /** Texto sin colores (para Vault, logs, etc.) */
    public static String plain(String s) {
        return PlainTextComponentSerializer.plainText().serialize(parse(s));
    }
}
