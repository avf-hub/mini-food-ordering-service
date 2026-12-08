package ru.javaops.cloudjava.menuservice.service.impl;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import ru.javaops.cloudjava.menuservice.BaseTest;
import ru.javaops.cloudjava.menuservice.dto.MenuItemDto;
import ru.javaops.cloudjava.menuservice.dto.SortBy;
import ru.javaops.cloudjava.menuservice.exception.MenuServiceException;
import ru.javaops.cloudjava.menuservice.service.MenuService;
import ru.javaops.cloudjava.menuservice.storage.model.Category;
import ru.javaops.cloudjava.menuservice.storage.repositories.MenuItemRepository;
import ru.javaops.cloudjava.menuservice.testutils.TestData;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static ru.javaops.cloudjava.menuservice.testutils.TestData.MENU_ID_NOT_FOUND;
import static ru.javaops.cloudjava.menuservice.testutils.TestData.MENU_TEST_NAME;

@SpringBootTest
public class MenuServiceImplTest extends BaseTest {

    @Autowired
    private MenuService menuService;
    @Autowired
    private MenuItemRepository repository;

    @Test
    void getMenusFor_DRINKS_returnsCorrectList() {
        List<MenuItemDto> drinks = menuService.getMenusFor(Category.DRINKS, SortBy.AZ);
        assertThat(drinks).hasSize(3);
        assertElementsInOrder(drinks, MenuItemDto::getName, List.of(MENU_TEST_NAME, "Tea", "Wine"));
    }

    @Test
    void createMenuItem_createsMenuItem() {
        var dto = TestData.createMenuRequest();
        // Вычитаем некоторое количество наносекунд из-за возможных проблем со сравнением дат (проявляется на Windows,
        // при тестировании на Ubuntu и Mac такой проблемы не возникало)
        // так как Postgres не поддерживает точность дат до наносекунд из коробки
        var now = LocalDateTime.now().minusNanos(1000);
        MenuItemDto result = menuService.createMenuItem(dto);
        assertThat(result.getId()).isNotNull();
        assertFieldsEquality(result, dto, "name", "description", "price", "imageUrl", "timeToCook");
        assertThat(result.getCreatedAt()).isAfter(now);
        assertThat(result.getUpdatedAt()).isAfter(now);
    }

    @Test
    void getMenu_returnsMenu_wenMenuIsExists() {
        var id = getIdByName(MENU_TEST_NAME);
        var menu = menuService.getMenu(id);
        assertThat(menu).isNotNull();
        assertThat(menu.getName()).isEqualTo(MENU_TEST_NAME);
        assertThat(menu.getId()).isNotNull();
    }

    @Test
    void getMenu_returnsMenu_wenMenuIsNotExists() {
        assertThrows(
                MenuServiceException.class,
                () -> menuService.getMenu(MENU_ID_NOT_FOUND)
        );
    }

    @Test
    void removeMenu_removesMenu() {
        var id = getIdByName(MENU_TEST_NAME);
        menuService.deleteMenuItem(id);
        var removedItem = repository.findById(id);
        assertThat(removedItem).isNull();
    }

    @Test
    void createMenu_throwsWhenMenuWithThatNameExists() {
        var dto = TestData.createMenuRequest();
        dto.setName(MENU_TEST_NAME);
        assertThrows(
                MenuServiceException.class,
                () -> menuService.createMenuItem(dto)
        );
    }

    @Test
    void createMenuItem_throwsWhenItemWithThatNameExists() {
        var dto = TestData.createMenuRequest();
        dto.setName(MENU_TEST_NAME);
        assertThrows(
                MenuServiceException.class,
                () -> menuService.createMenuItem(dto)
        );
    }

    @Test
    void updateMenu_updatesMenu_whenItemExists() {
        var id = getIdByName(MENU_TEST_NAME);
        var update = TestData.updateMenuFullRequest();
        MenuItemDto updated = menuService.updateMenuItem(id, update);
        assertFieldsEquality(updated, update, "name", "description", "price", "timeToCook", "imageUrl");
    }

    @Test
    void updateMenuItem_throws_whenNoItemInDb() {
        var update = TestData.updateMenuFullRequest();
        assertThrows(
                MenuServiceException.class,
                () -> menuService.updateMenuItem(MENU_ID_NOT_FOUND, update)
        );
    }

    @Test
    void updateMenu_throws_whenUpdateRequestContainsNotUniqueName() {
        var id = getIdByName(MENU_TEST_NAME);
        var update = TestData.updateMenuFullRequest();
        update.setName(MENU_TEST_NAME);
        assertThrows(MenuServiceException.class,
                () -> menuService.updateMenuItem(id, update));
    }
}
