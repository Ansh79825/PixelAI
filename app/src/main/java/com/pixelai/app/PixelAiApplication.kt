package com.pixelai.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class PixelAiApplication : Application(), ImageLoaderFactory {

    @Inject
    lateinit var customImageLoader: ImageLoader

    override fun newImageLoader(): ImageLoader = customImageLoader
}

