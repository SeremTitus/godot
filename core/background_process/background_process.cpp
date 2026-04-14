/**************************************************************************/
/*  background_process.cpp                                                */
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

#include "background_process.h"

#include "core/object/class_db.h"

BackgroundProcess *BackgroundProcess::singleton = nullptr;
BackgroundProcessPlatform *BackgroundProcess::platform_interface = nullptr;
bool BackgroundProcess::running_in_background_service = false;

void BackgroundProcess::_bind_methods() {
	ClassDB::bind_method(D_METHOD("start_background_service", "script", "notification_title", "notification_text"), &BackgroundProcess::start_background_service);
	ClassDB::bind_method(D_METHOD("is_background_service_running"), &BackgroundProcess::is_background_service_running);
	ClassDB::bind_method(D_METHOD("has_background_service_notification_permission"), &BackgroundProcess::has_background_service_notification_permission);
	ClassDB::bind_method(D_METHOD("request_background_service_notification_permission"), &BackgroundProcess::request_background_service_notification_permission);
	ClassDB::bind_method(D_METHOD("is_running_in_background_service"), &BackgroundProcess::is_running_in_background_service);
	ClassDB::bind_method(D_METHOD("stop_background_service"), &BackgroundProcess::stop_background_service);
}

BackgroundProcess *BackgroundProcess::get_singleton() {
	return singleton;
}

void BackgroundProcess::set_platform_interface(BackgroundProcessPlatform *p_platform_interface) {
	platform_interface = p_platform_interface;
}

void BackgroundProcess::set_running_in_background_service(bool p_running_in_background_service) {
	running_in_background_service = p_running_in_background_service;
}

bool BackgroundProcess::start_background_service(const Ref<Script> &p_script, const String &p_notification_title, const String &p_notification_text) {
	ERR_FAIL_COND_V_MSG(p_script.is_null(), false, "Background service entry script is null.");

	const String script_path = p_script->get_path();
	ERR_FAIL_COND_V_MSG(script_path.is_empty(), false, "Background service entry script must have a non-empty resource path.");

	if (platform_interface == nullptr) {
		return false;
	}

	return platform_interface->start_background_service(script_path, p_notification_title, p_notification_text);
}

bool BackgroundProcess::is_background_service_running() const {
	if (platform_interface == nullptr) {
		return false;
	}

	return platform_interface->is_background_service_running();
}

bool BackgroundProcess::has_background_service_notification_permission() const {
	if (platform_interface == nullptr) {
		return false;
	}

	return platform_interface->has_background_service_notification_permission();
}

bool BackgroundProcess::request_background_service_notification_permission() {
	if (platform_interface == nullptr) {
		return false;
	}

	return platform_interface->request_background_service_notification_permission();
}

bool BackgroundProcess::is_running_in_background_service() const {
	return running_in_background_service;
}

bool BackgroundProcess::stop_background_service() {
	if (platform_interface == nullptr) {
		return false;
	}

	return platform_interface->stop_background_service();
}

BackgroundProcess::BackgroundProcess() {
	singleton = this;
}

BackgroundProcess::~BackgroundProcess() {
	singleton = nullptr;
}
