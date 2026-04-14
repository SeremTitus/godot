/**************************************************************************/
/*  background_process.h                                                  */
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

#pragma once

#include "core/background_process/background_process_platform.h"
#include "core/object/object.h"
#include "core/object/script_language.h"

class BackgroundProcess : public Object {
	GDCLASS(BackgroundProcess, Object);

	static BackgroundProcess *singleton;
	static BackgroundProcessPlatform *platform_interface;
	static bool running_in_background_service;

	static void _bind_methods();

public:
	static BackgroundProcess *get_singleton();
	static void set_platform_interface(BackgroundProcessPlatform *p_platform_interface);
	static void set_running_in_background_service(bool p_running_in_background_service);

	bool start_background_service(const Ref<Script> &p_script, const String &p_notification_title, const String &p_notification_text);
	bool is_background_service_running() const;
	bool has_background_service_notification_permission() const;
	bool request_background_service_notification_permission();
	bool is_running_in_background_service() const;
	bool stop_background_service();

	BackgroundProcess();
	~BackgroundProcess();
};
