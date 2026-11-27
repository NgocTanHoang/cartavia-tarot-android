package com.cartavia.app.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cartavia.app.R
import com.cartavia.app.core.designsystem.theme.CartaviaTheme

enum class CartaviaLogoVariant {
    Symbol,
    Compact,
    Primary
}

@Composable
fun CartaviaLogo(
    modifier: Modifier = Modifier,
    variant: CartaviaLogoVariant = CartaviaLogoVariant.Primary
) {
    val goldTint = ColorFilter.tint(CartaviaTheme.extendedColors.goldAccent)
    val contentDesc = stringResource(id = R.string.cd_cartavia_logo)
    val tokens = CartaviaTheme.tokens

    when (variant) {
        CartaviaLogoVariant.Symbol -> {
            Image(
                painter = painterResource(id = R.drawable.ic_cartavia_symbol_small),
                contentDescription = contentDesc,
                colorFilter = goldTint,
                modifier = modifier.size(36.dp)
            )
        }

        CartaviaLogoVariant.Compact -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_cartavia_symbol_small),
                    contentDescription = contentDesc,
                    colorFilter = goldTint,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(tokens.spaceSm))
                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 4.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        CartaviaLogoVariant.Primary -> {
            Column(
                modifier = modifier,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_cartavia_symbol),
                    contentDescription = contentDesc,
                    colorFilter = goldTint,
                    modifier = Modifier.size(72.dp)
                )
                Spacer(modifier = Modifier.height(tokens.spaceSm))
                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 6.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(tokens.spaceXs))
                Text(
                    text = stringResource(id = R.string.brand_tagline).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 2.4.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CartaviaLogoLightPreview() {
    CartaviaTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CartaviaLogo(
                variant = CartaviaLogoVariant.Primary,
                modifier = Modifier.padding(CartaviaTheme.tokens.spaceLg)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CartaviaLogoDarkPreview() {
    CartaviaTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CartaviaLogo(
                variant = CartaviaLogoVariant.Compact,
                modifier = Modifier.padding(CartaviaTheme.tokens.spaceMd)
            )
        }
    }
}
