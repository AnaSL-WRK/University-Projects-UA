package ua.tqs.tocanet.sportequipmentrenting.ui;

import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import java.time.Duration; 

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class SearchBarUITest {

    private static WebDriver driver;

    @BeforeAll
    static void setup() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless");  // remove if you want to see the browser
        driver = new ChromeDriver(options);
    }

    @AfterAll
    static void teardown() {
        if (driver != null) driver.quit();
    }

    @Test
    @Order(1)
    void test_pageLoadsAndShowsInitialResults() throws InterruptedException {
        driver.get("http://localhost:8080/index.html");

        Thread.sleep(1000); // wait for JS to fetch items

        WebElement status = driver.findElement(By.id("status"));
        assertTrue(status.getText().contains("Encontrados"), "Status should show results");
    }

    @Test
    @Order(2)
    void test_searchReturnsCorrectResults() throws InterruptedException {
        driver.get("http://localhost:8080/index.html");

        Thread.sleep(700);

        WebElement search = driver.findElement(By.id("search-input"));
        WebElement button = driver.findElement(By.id("search-button"));

        search.clear();
        search.sendKeys("Bola");
        button.click();

        Thread.sleep(700);

        WebElement resultCard = driver.findElement(By.className("item-card"));
        assertTrue(resultCard.getText().contains("Bola"), "The search should find items with 'Bola'");
    }

   @Test
    @Order(3)
    void test_paginationButtons() {
        driver.get("http://localhost:8080/index.html");

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(5));

        // Esperar que a paginação seja renderizada
        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("pagination")));

        // Esperar que os botões de página apareçam (pelo menos 2)
        wait.until(driver -> driver.findElements(By.cssSelector("button.page-number")).size() > 1);

        java.util.List<WebElement> pages = driver.findElements(By.cssSelector("button.page-number"));
        assertTrue(pages.size() > 1, "Deve haver múltiplas páginas para teste.");

        // Identificar página ativa inicial
        WebElement activePage = driver.findElement(By.cssSelector("button.page-number.active"));
        String initialPageNumber = activePage.getText();

        // Clicar na página 2
        WebElement page2 = pages.get(1); // index 1 = página 2
        page2.click();

        // Esperar que a página ativa mude
        wait.until(ExpectedConditions.not(
            ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("button.page-number.active"), initialPageNumber
            )
        ));

        WebElement newActive = driver.findElement(By.cssSelector("button.page-number.active"));
        assertEquals("2", newActive.getText(), "Página ativa deve mudar para 2 após clique.");
    }

}
