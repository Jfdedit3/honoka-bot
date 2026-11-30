package bot.honoka.app.data.api

import androidx.annotation.StringRes
import bot.honoka.app.R

/**
 * Chat models published on docs.x.ai as of November 2026.
 * A custom id can still be saved from the settings screen when xAI ships a new one.
 */
data class GrokModel(
    val id: String,
    @StringRes val labelRes: Int,
    @StringRes val descriptionRes: Int,
)

const val DEFAULT_MODEL_ID = "grok-4.7"

val GROK_MODELS = listOf(
    GrokModel("grok-4.7", R.string.model_47_label, R.string.model_47_desc),
    GrokModel("grok-4.6", R.string.model_46_label, R.string.model_46_desc),
    GrokModel("grok-4.5", R.string.model_45_label, R.string.model_45_desc),
    GrokModel("grok-4.3", R.string.model_43_label, R.string.model_43_desc),
    GrokModel(
        "grok-4.20-0309-non-reasoning",
        R.string.model_420_label,
        R.string.model_420_desc,
    ),
    GrokModel(
        "grok-4.20-0309-reasoning",
        R.string.model_420r_label,
        R.string.model_420r_desc,
    ),
)

