extends Node

class BuilderTarget extends RefCounted:
	var builder_prop := ""

	func builder_method() -> void:
		pass

func test():
	var instance := BuilderTarget {
		build➡
	}
