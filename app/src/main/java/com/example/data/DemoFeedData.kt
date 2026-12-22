package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.R

data class DiningFeedItem(
    val id: Int,
    @StringRes val titleRes: Int,
    @StringRes val categoryRes: Int,
    @StringRes val readTimeRes: Int,
    @StringRes val summaryRes: Int,
    @DrawableRes val imageRes: Int
)

object DemoFeedData {
    val items: List<DiningFeedItem> = listOf(
        DiningFeedItem(
            id = 1,
            titleRes = R.string.feed_1_title,
            categoryRes = R.string.feed_1_cat,
            readTimeRes = R.string.feed_1_time,
            summaryRes = R.string.feed_1_summary,
            imageRes = R.drawable.img_feed_ramen_1797905779593
        ),
        DiningFeedItem(
            id = 2,
            titleRes = R.string.feed_2_title,
            categoryRes = R.string.feed_2_cat,
            readTimeRes = R.string.feed_2_time,
            summaryRes = R.string.feed_2_summary,
            imageRes = R.drawable.img_feed_nasigoreng_1797905782156
        ),
        DiningFeedItem(
            id = 3,
            titleRes = R.string.feed_3_title,
            categoryRes = R.string.feed_3_cat,
            readTimeRes = R.string.feed_3_time,
            summaryRes = R.string.feed_3_summary,
            imageRes = R.drawable.img_feed_kopi_1797905780677
        ),
        DiningFeedItem(
            id = 4,
            titleRes = R.string.feed_4_title,
            categoryRes = R.string.feed_4_cat,
            readTimeRes = R.string.feed_4_time,
            summaryRes = R.string.feed_4_summary,
            imageRes = R.drawable.img_hero_dining_1797905779666
        ),
        DiningFeedItem(
            id = 5,
            titleRes = R.string.feed_5_title,
            categoryRes = R.string.feed_5_cat,
            readTimeRes = R.string.feed_5_time,
            summaryRes = R.string.feed_5_summary,
            imageRes = R.drawable.img_feed_ramen_1797905779593
        ),
        DiningFeedItem(
            id = 6,
            titleRes = R.string.feed_6_title,
            categoryRes = R.string.feed_6_cat,
            readTimeRes = R.string.feed_6_time,
            summaryRes = R.string.feed_6_summary,
            imageRes = R.drawable.img_feed_nasigoreng_1797905782156
        )
    )
}
