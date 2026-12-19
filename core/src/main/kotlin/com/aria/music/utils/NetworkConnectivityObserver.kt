package com.aria.music.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

class NetworkConnectivityObserver(context: Context) {
  private val connectivityManager =
    context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

  private val _networkStatus = Channel<Boolean>(Channel.CONFLATED)
  val networkStatus = _networkStatus.receiveAsFlow()

  private val networkCallback =
    object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        _networkStatus.trySend(true)
      }

      override fun onLost(network: Network) {
        // Another network (e.g. mobile data after Wi-Fi drops) may still be usable.
        _networkStatus.trySend(isCurrentlyConnected())
      }
    }

  init {
    val request =
      NetworkRequest.Builder()
        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED)
        .build()

    try {
      connectivityManager.registerNetworkCallback(request, networkCallback)
    } catch (e: Exception) {

      _networkStatus.trySend(true)
    }

    val isInitiallyConnected = isCurrentlyConnected()
    _networkStatus.trySend(isInitiallyConnected)
  }

  fun unregister() {
    connectivityManager.unregisterNetworkCallback(networkCallback)
  }

  fun isCurrentlyConnected(): Boolean {
    return try {
      val activeNetwork = connectivityManager.activeNetwork
      val networkCapabilities = connectivityManager.getNetworkCapabilities(activeNetwork)

      val hasInternet =
        networkCapabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

      // Not requiring VALIDATED: phones without Google connectivity checks never get that flag
      // and were treated as permanently offline. Real failures are handled by playback retries.
      hasInternet
    } catch (e: Exception) {
      false
    }
  }
}
