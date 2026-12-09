package com.example.mobiledev.ui.common

import androidx.annotation.StringRes
import com.example.mobiledev.R
import com.example.mobiledev.data.model.StoreCategory

/** Welke tekst (uit strings.xml) hoort bij welke categorie. */
@StringRes
fun StoreCategory.labelRes(): Int = when (this) {
    StoreCategory.BAKER -> R.string.category_baker
    StoreCategory.SUPERMARKET -> R.string.category_supermarket
    StoreCategory.RESTAURANT -> R.string.category_restaurant
    StoreCategory.BUTCHER -> R.string.category_butcher
    StoreCategory.GREENGROCER -> R.string.category_greengrocer
    StoreCategory.OTHER -> R.string.category_other
}