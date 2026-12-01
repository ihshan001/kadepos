package com.example

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.data.model.ProductEntity
import com.example.ui.design.PageScreen
import com.example.ui.design.ShopHeader
import com.example.ui.theme.KadeTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the pieces of the new Sell screen that are pure presentation, so a
 * regression in the design system shows up as a diff in CI rather than being
 * discovered on a shop's phone.
 *
 * These deliberately avoid `PosViewModel`: it needs an Application, a database
 * and a printer, none of which belong in a layout test. The cards themselves are
 * the part most likely to drift.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class SellScreenScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  private fun sampleProduct(id: Long, name: String, price: Double, stock: Double = 24.0) =
    ProductEntity(
      id = id,
      name = name,
      sellingPrice = price,
      currentStock = stock,
      unit = "Piece",
      category = "Electronics",
      shopType = "ELECTRONICS"
    )

  @Test
  fun product_grid_card_states() {
    composeTestRule.setContent {
      KadeTheme {
        PageScreen(
          header = {
            ShopHeader(
              shopName = "Haaz Perfume",
              staffName = "Zayaan",
              isOnline = true,
              onMenu = {},
              onSearch = {},
              onAlerts = {},
              alertCount = 3,
              onProfile = {}
            )
          }
        ) {
          androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize()) {
            androidx.compose.foundation.layout.Row {
              com.example.ui.screens.sell.ProductGridCard(
                product = sampleProduct(1, "20W Fast Wall Charger", 1650.0, 51.0),
                cartQty = 0.0,
                onClick = {},
                onFavourite = {},
                onMore = {},
                modifier = Modifier.weight(1f)
              )
              com.example.ui.screens.sell.ProductGridCard(
                product = sampleProduct(2, "3-Way Extension Cord 2m", 1450.0, 45.0)
                  .copy(isFavourite = true),
                cartQty = 2.0,
                onClick = {},
                onFavourite = {},
                onMore = {},
                modifier = Modifier.weight(1f)
              )
            }
            androidx.compose.foundation.layout.Row {
              // Out of stock must stay visible, greyed, never hidden.
              com.example.ui.screens.sell.ProductGridCard(
                product = sampleProduct(3, "9W LED Bulb", 380.0, 0.0),
                cartQty = 0.0,
                onClick = {},
                onFavourite = {},
                onMore = {},
                modifier = Modifier.weight(1f)
              )
              com.example.ui.screens.sell.ProductGridCard(
                product = sampleProduct(4, "AA Alkaline Batteries (4 Pack)", 580.0, 3.0),
                cartQty = 0.0,
                onClick = {},
                onFavourite = {},
                onMore = {},
                modifier = Modifier.weight(1f)
              )
            }
          }
        }
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/sell_cards.png")
  }
}
