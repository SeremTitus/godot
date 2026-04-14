/**************************************************************************/
/*  BackgroundGodotService.kt                                             */
/**************************************************************************/
/*                         This file is part of:                          */
/*                             GODOT ENGINE                               */
/*                        https://godotengine.org                         */
/**************************************************************************/
/* Copyright (c) 2014-present Godot Engine contributors (see AUTHORS.md). */
/* Copyright (c) 2007-2014 Juan Linietsky, Ariel Manzur.                  */
/*                                                                        */
/* Permission is hereby granted, free of charge, to any person obtaining  */
/* a copy of this software and associated documentation files (the        */
/* "Software"), to deal in the Software without restriction, including    */
/* without limitation the rights to use, copy, modify, merge, publish,    */
/* distribute, sublicense, and/or sell copies of the Software, and to     */
/* permit persons to whom the Software is furnished to do so, subject to  */
/* the following conditions:                                              */
/*                                                                        */
/* The above copyright notice and this permission notice shall be         */
/* included in all copies or substantial portions of the Software.        */
/*                                                                        */
/* THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,        */
/* EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF     */
/* MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. */
/* IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY   */
/* CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,   */
/* TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE      */
/* SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.                 */
/**************************************************************************/

package org.godotengine.godot.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.util.Log
import org.godotengine.godot.Godot
import org.godotengine.godot.GodotHost
import org.godotengine.godot.GodotLib
import org.godotengine.godot.R
import org.godotengine.godot.utils.CommandLineFileParser
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Headless foreground service hosting a dedicated Godot instance.
 */
class BackgroundGodotService : Service() {

	companion object {
		private val TAG = BackgroundGodotService::class.java.simpleName

		const val ACTION_START = "org.godotengine.godot.service.background.START"
		const val ACTION_STOP = "org.godotengine.godot.service.background.STOP"

		const val EXTRA_SCRIPT_PATH = "scriptPath"
		const val EXTRA_NOTIFICATION_TITLE = "notificationTitle"
		const val EXTRA_NOTIFICATION_TEXT = "notificationText"

		private const val NOTIFICATION_CHANNEL_ID = "godot_background_service"
		private const val NOTIFICATION_ID = 97531
	}

	private val mainHandler = Handler(Looper.getMainLooper())
	private val engineRunning = AtomicBoolean(false)
	private var commandLineParams: List<String> = emptyList()

	private val godot: Godot by lazy { Godot.getInstance(applicationContext) }

	private inner class BackgroundHost : GodotHost {
		override fun getActivity() = null

		override fun getGodot(): Godot = this@BackgroundGodotService.godot

		override fun getCommandLine(): List<String> = this@BackgroundGodotService.commandLineParams

		override fun runOnHostThread(action: Runnable) {
			if (Thread.currentThread() != mainHandler.looper.thread) {
				mainHandler.post(action)
			} else {
				action.run()
			}
		}

		override fun onGodotForceQuit(instance: Godot) = stopIfCurrentInstance(instance)

		override fun onGodotRestartRequested(instance: Godot) = stopIfCurrentInstance(instance)
	}

	private val host = BackgroundHost()

	override fun onCreate() {
		Log.d(TAG, "OnCreate")
		super.onCreate()
		godot
	}

	override fun onBind(intent: Intent?): IBinder? = null

	override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
		when (intent?.action) {
			ACTION_STOP -> {
				requestStop()
				return START_NOT_STICKY
			}
			ACTION_START -> {
				val scriptPath = intent.getStringExtra(EXTRA_SCRIPT_PATH).orEmpty()
				if (scriptPath.isBlank()) {
					Log.e(TAG, "Missing background service script path")
					stopSelf()
					return START_NOT_STICKY
				}

				val title = intent.getStringExtra(EXTRA_NOTIFICATION_TITLE).orEmpty()
				val text = intent.getStringExtra(EXTRA_NOTIFICATION_TEXT).orEmpty()
				startServiceIfNeeded(scriptPath, title, text)
				return START_NOT_STICKY
			}
			else -> {
				Log.w(TAG, "Unknown background service action: ${intent?.action}")
				return START_NOT_STICKY
			}
		}
	}

	@Synchronized
	private fun startServiceIfNeeded(scriptPath: String, notificationTitle: String, notificationText: String) {
		if (engineRunning.get()) {
			return
		}

		startAsForeground(notificationTitle, notificationText)
		commandLineParams = buildCommandLine(scriptPath)
		engineRunning.set(true)

		Thread({
			var initialized = false
			try {
				initialized = godot.initEngine(host, commandLineParams, host.getHostPlugins(godot))
				if (!initialized) {
					Log.e(TAG, "Unable to initialize headless background Godot instance")
				} else {
					while (engineRunning.get()) {
						GodotLib.step()
					}
				}
			} catch (t: Throwable) {
				Log.e(TAG, "Background service loop failed", t)
			} finally {
				if (initialized) {
					try {
						GodotLib.ondestroy()
					} catch (e: Exception) {
						Log.w(TAG, "Unable to destroy Godot engine", e)
					}
				}
				forceQuitService()
			}
		}, "GodotBackgroundService").start()
	}

	private fun startAsForeground(notificationTitle: String, notificationText: String) {
		ensureNotificationChannel()
		val notification = buildNotification(notificationTitle, notificationText)
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
			startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
		} else {
			startForeground(NOTIFICATION_ID, notification)
		}
	}

	private fun ensureNotificationChannel() {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
			return
		}

		val manager = getSystemService(NotificationManager::class.java) ?: return
		val channel = NotificationChannel(
			NOTIFICATION_CHANNEL_ID,
			getString(R.string.background_service_channel_name),
			NotificationManager.IMPORTANCE_LOW
		).apply {
			description = getString(R.string.background_service_channel_description)
			setShowBadge(false)
			enableVibration(false)
			setSound(null, null)
			lockscreenVisibility = Notification.VISIBILITY_PRIVATE
		}
		manager.createNotificationChannel(channel)
	}

	private fun buildNotification(notificationTitle: String, notificationText: String): Notification {
		val title = notificationTitle.ifBlank { getString(R.string.godot_project_name_string) }
		val text = notificationText.ifBlank { getString(R.string.background_service_notification_text_default) }

		val stopIntent = Intent(this, BackgroundGodotService::class.java).apply {
			action = ACTION_STOP
		}
		val stopPendingIntent = PendingIntent.getService(
			this,
			0,
			stopIntent,
			PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
		)

		val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			Notification.Builder(this, NOTIFICATION_CHANNEL_ID)
		} else {
			Notification.Builder(this)
		}
			.setSmallIcon(R.mipmap.icon)
			.setContentTitle(title)
			.setContentText(text)
			.setOngoing(true)
			.setOnlyAlertOnce(true)
			.setShowWhen(false)
			.setCategory(Notification.CATEGORY_SERVICE)
			.addAction(
				Notification.Action.Builder(
					Icon.createWithResource(this, R.mipmap.icon),
					getString(R.string.background_service_stop_action),
					stopPendingIntent
				).build()
			)

		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
			builder.setPriority(Notification.PRIORITY_LOW)
			builder.setSound(null)
			builder.setVibrate(longArrayOf(0L))
		}

		return builder.build()
	}

	private fun loadProjectCommandLine(): List<String> {
		return try {
			CommandLineFileParser.parseCommandLine(assets.open("_cl_"))
		} catch (_: Exception) {
			emptyList()
		}
	}

	private fun buildCommandLine(scriptPath: String): List<String> {
		return loadProjectCommandLine() + listOf("--headless", "--background-service-script", scriptPath)
	}

	private fun stopIfCurrentInstance(instance: Godot) {
		if (instance === godot) {
			requestStop()
		}
	}

	private fun requestStop() {
		engineRunning.set(false)
	}

	private fun forceQuitService() {
		mainHandler.post {
			Log.d(TAG, "Force quitting service")
			stopForeground(STOP_FOREGROUND_REMOVE)
			stopSelf()
			Process.killProcess(Process.myPid())
			Runtime.getRuntime().exit(0)
		}
	}

	override fun onDestroy() {
		Log.d(TAG, "OnDestroy")
		requestStop()
		super.onDestroy()
	}
}
