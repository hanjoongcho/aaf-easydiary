package me.blog.korn123.easydiary.adapters

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.MultiTransformation
import com.bumptech.glide.load.Transformation
import com.bumptech.glide.load.resource.bitmap.BitmapTransformation
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestOptions
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.PostcardActivity
import me.blog.korn123.easydiary.extensions.EMPTY
import me.blog.korn123.easydiary.extensions.getDefaultDisplay
import me.blog.korn123.easydiary.fragments.PhotoFlexItemOptionFragment
import me.blog.korn123.easydiary.helper.BrightnessTransformation
import me.blog.korn123.easydiary.helper.ContrastTransformation
import me.blog.korn123.easydiary.helper.GrayscaleTransformation
import me.blog.korn123.easydiary.helper.InvertTransformation
import me.blog.korn123.easydiary.helper.PHOTO_CORNER_RADIUS_SCALE_FACTOR_SMALL
import me.blog.korn123.easydiary.helper.PhotoCropTransformation
import me.blog.korn123.easydiary.helper.PixelationTransformation
import me.blog.korn123.easydiary.helper.SepiaTransformation
import me.blog.korn123.easydiary.helper.VignetteTransformation
import kotlin.math.ceil
import kotlin.math.sqrt

class PhotoAdapter(
    val activity: AppCompatActivity,
    val postCardPhotoItems: List<PostCardPhotoItem>,
    private val dialogPositiveCallback: () -> Unit,
) : RecyclerView.Adapter<PhotoAdapter.PhotoViewHolder>() {
    private val glideOptionMap = hashMapOf<Int, Int>()

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): PhotoViewHolder {
        val view =
            LayoutInflater
                .from(parent.context)
                .inflate(R.layout.item_photo, parent, false)
        return PhotoViewHolder(view, activity, itemCount, this)
    }

    override fun onBindViewHolder(
        holder: PhotoViewHolder,
        position: Int,
    ) {
        postCardPhotoItems[position].let { postCardPhotoItem ->
//            if (itemCount == 2) {
//                holder.itemView.layoutParams = (holder.itemView.layoutParams as FlexboxLayoutManager.LayoutParams).apply {
//                    if (position == 0) {
//                        isWrapBefore = false
//                        flexGrow = 1F
//                    } else {
//                        isWrapBefore = true
//                        flexGrow = 0F
//                    }
//                }
//            }
            holder.bindTo(postCardPhotoItem)
        }
    }

    override fun getItemCount() = postCardPhotoItems.size

    fun onItemHolderClick(itemHolder: PhotoViewHolder) {
        val postCardPhotoItem = postCardPhotoItems[itemHolder.adapterPosition]
        // The photo of an encrypted diary is not shown, so there is nothing to crop or filter.
        if (postCardPhotoItem.isEncrypt) return
        PhotoFlexItemOptionFragment
            .newInstance(postCardPhotoItem)
            .apply {
                positiveCallback = { viewMode, filterMode, forceSinglePhotoPosition ->
                    postCardPhotoItem.viewMode = viewMode
                    postCardPhotoItem.filterMode = filterMode
                    postCardPhotoItem.forceSinglePhotoPosition = forceSinglePhotoPosition
                    itemHolder.bindTo(postCardPhotoItem)
                    dialogPositiveCallback.invoke()
                    notifyDataSetChanged()
                }
            }.show(activity.supportFragmentManager, String.EMPTY)
    }

//    fun getFlexDirection(): Int = when (activity.resources.configuration.orientation == ORIENTATION_PORTRAIT) {
//        true -> {
//            when (itemCount) {
//                3, 5, 6 -> FlexDirection.COLUMN
//                else -> FlexDirection.ROW
//            }
//        }
//        false -> FlexDirection.COLUMN
//    }

    class PhotoViewHolder(
        itemView: View,
        val activity: Activity,
        private val itemCount: Int,
        val adapter: PhotoAdapter,
    ) : RecyclerView.ViewHolder(itemView) {
        private val imageView: ImageView = itemView.findViewById(R.id.photo)

        init {
            if (itemView is ViewGroup) {
                itemView.setOnClickListener {
                    adapter.onItemHolderClick(this)
                }
            }
        }

        fun bindTo(postCardPhotoItem: PostCardPhotoItem) {
            val point = activity.getDefaultDisplay()
            val height = PostcardActivity.calcPhotoGridHeight(activity)
            val size = if (point.x > point.y) height else point.x

            if (postCardPhotoItem.forceSinglePhotoPosition) {
                imageView.layoutParams.width = size
                imageView.layoutParams.height = size
            } else {
                when (itemCount) {
                    1 -> {
                        imageView.layoutParams.width = size
                        imageView.layoutParams.height = size
                    }

                    else -> {
                        size.div(ceil(sqrt(itemCount.toFloat()))).toInt().run {
                            imageView.layoutParams.width = this
                            imageView.layoutParams.height = this
                        }
                    }
                }
            }

            applyOption(imageView.context, postCardPhotoItem.photoUri, postCardPhotoItem.viewMode, postCardPhotoItem.filterMode, imageView, postCardPhotoItem.isEncrypt)
        }

        fun getStatusBarHeight(): Int {
            var result = 0
            val resourceId = activity.resources.getIdentifier("status_bar_height", "dimen", "android")
            if (resourceId > 0) {
                result = activity.resources.getDimensionPixelSize(resourceId)
            }
            return result
        }

        companion object {
            fun getCropType(viewMode: Int): PhotoCropTransformation.CropType? =
                when (viewMode) {
                    1 -> PhotoCropTransformation.CropType.TOP
                    2 -> PhotoCropTransformation.CropType.CENTER
                    3 -> PhotoCropTransformation.CropType.BOTTOM
                    else -> null
                }

            /**
             * The index of `options_spinner_filter_mode`: 0 is `No Filter`, then Sepia, Contrast, Invert,
             * Pixelation, Brightness, Vignette and Gray Scale at 1..7. The array is in the same order in
             * every locale, so the index alone decides the filter.
             */
            private fun createBitmapTransformation(filterMode: Int): BitmapTransformation? =
                when (filterMode) {
                    1 -> SepiaTransformation()
                    2 -> ContrastTransformation()
                    3 -> InvertTransformation()
                    4 -> PixelationTransformation()
                    5 -> BrightnessTransformation()
                    6 -> VignetteTransformation()
                    7 -> GrayscaleTransformation()
                    else -> null
                }

            private fun createCropTransformation(
                viewMode: Int,
                width: Int,
                height: Int,
            ): PhotoCropTransformation? = getCropType(viewMode)?.let { PhotoCropTransformation(width, height, it) }

            fun applyOption(
                context: Context,
                photoUri: String,
                viewMode: Int,
                filterMode: Int,
                imageView: ImageView,
                isEncrypt: Boolean = false,
            ) {
                if (isEncrypt) {
                    // Same padlock placeholder the reading screen and the diary cards use for a
                    // photo of an encrypted diary.
                    imageView.scaleType = ImageView.ScaleType.CENTER
                    imageView.setImageResource(R.drawable.ic_padlock)
                    return
                }
                imageView.scaleType = ImageView.ScaleType.FIT_CENTER

                // The filter runs first and the crop cuts the result, the order the transformations were
                // drawn in before: a vignette is measured from the middle of the whole photo, not of the crop.
                val width = imageView.layoutParams.width
                val height = imageView.layoutParams.height
                val transformations = mutableListOf<Transformation<Bitmap>>()
                createBitmapTransformation(filterMode)?.let { transformations.add(it) }
                createCropTransformation(viewMode, width, height)?.let { transformations.add(it) }
                transformations.add(RoundedCorners((width * PHOTO_CORNER_RADIUS_SCALE_FACTOR_SMALL).toInt()))

                Glide.with(context)
                    .load(photoUri)
                    .apply(RequestOptions().transform(MultiTransformation(transformations)))
                    .into(imageView)
            }
        }
    }

    data class PostCardPhotoItem(
        val photoUri: String,
        val position: Int,
        var viewMode: Int,
        var filterMode: Int,
        var forceSinglePhotoPosition: Boolean = false,
        val isEncrypt: Boolean = false,
    )
}
