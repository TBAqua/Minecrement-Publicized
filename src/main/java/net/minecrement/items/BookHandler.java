package net.minecrement.items;

import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerUseItemEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.WrittenBookContent;
import net.minestom.server.network.packet.server.play.OpenBookPacket;
import net.minestom.server.timer.TaskSchedule;
import net.minestom.server.network.packet.server.play.SetPlayerInventorySlotPacket;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * Builds and serves the ritual lore book. The book text is loaded from the {@code ritual_book.txt}
 * resource (split into pages on {@code ---PAGE---} markers) into both a clickable written-book item and
 * an openable {@link Book}, and a listener opens any written/writable book a player uses.
 */
public final class BookHandler {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final ItemStack book = createBookFromResource("The Ritual", "Ritualist", "ritual_book.txt");
    private static final Book bookBuilderBook = createBookFromBookBuilder();

    /**
     * Registers the listener that opens a book when a player uses a written or writable book item.
     */
    public static void register() {
        MinecraftServer.getGlobalEventHandler().addListener(PlayerUseItemEvent.class, event -> {
            var player = event.getPlayer();
            var hand = event.getHand();
            var item = event.getItemStack();

            if (item.material() == Material.WRITTEN_BOOK ||
                    item.material() == Material.WRITABLE_BOOK) {

                player.sendPacket(new OpenBookPacket(hand));
            }
        });
    }

    /**
     * Opens the ritual book for a player.
     *
     * @param player the player to show the book to
     */
    public static void openBook(Player player) {
        player.openBook(createBookFromBookBuilder());
    }

    /**
     * Builds a clickable written-book item from a text resource, paginated on {@code ---PAGE---}
     * markers.
     *
     * @param title        the book title
     * @param author       the book author
     * @param resourcePath the classpath resource holding the book text
     * @return the written-book item
     */
    private static ItemStack createBookFromResource(String title, String author, String resourcePath) {
        try (InputStream stream = BookHandler.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (stream == null) {
                throw new IllegalArgumentException("Book resource not found: " + resourcePath);
            }

            String text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);

            List<Component> pages = Arrays.stream(text.split("\\R---PAGE---\\R"))
                    .map(String::trim)
                    .filter(page -> !page.isEmpty())
                    .map(page -> (Component) Component.text(page))
                    .toList();

            return ItemStack.builder(Material.WRITTEN_BOOK)
                    .set(DataComponents.WRITTEN_BOOK_CONTENT,
                            new WrittenBookContent(title, author, pages))
                    .set(DataComponents.LORE, List.of(miniMessage.deserialize("<!italic><yellow>Click to open book!"))).build();

        } catch (Exception e) {
            throw new RuntimeException("Failed to load book resource: " + resourcePath, e);
        }
    }

    /**
     * Builds an openable {@link Book} from the ritual book text resource, paginated on
     * {@code ---PAGE---} markers.
     *
     * @return the openable book
     */
    private static Book createBookFromBookBuilder() {
        try (InputStream stream = BookHandler.class.getClassLoader().getResourceAsStream("ritual_book.txt")) {
            if (stream == null) {
                throw new IllegalArgumentException("Book resource not found: ritual_book.txt");
            }

            String text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);

            List<Component> pages = Arrays.stream(text.split("\\R---PAGE---\\R"))
                    .map(String::trim)
                    .filter(page -> !page.isEmpty())
                    .map(page -> (Component) Component.text(page))
                    .toList();

            Book.Builder bookBuilder = Book.builder();
            for (Component page : pages) {
                bookBuilder.addPage(page);
            }
            return bookBuilder.build();

        } catch (Exception e) {
            throw new RuntimeException("Failed to load book of the booker builder book: ritual_book.txt", e);
        }
    }

    /**
     * @return the ritual book as a clickable written-book item
     */
    public static ItemStack getRitualBook() {
        return book;
    }

    /**
     * @return the ritual book as an openable {@link Book}
     */
    public static Book getBookBuilderBook() {
        return bookBuilderBook;
    }
}
