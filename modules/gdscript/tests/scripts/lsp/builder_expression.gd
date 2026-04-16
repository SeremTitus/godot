extends Node

class BuilderTarget extends RefCounted:
#     ^^^^^^^^^^^^^ target_type
	var builder_prop := ""
#       ^^^^^^^^^^^^ prop_decl

	func builder_method() -> void:
#        ^^^^^^^^^^^^^^ method_decl
		pass

func external_helper():
#    ^^^^^^^^^^^^^^^ helper_decl
	pass

func test():
	var outer_value := "Hello"
#       ^^^^^^^^^^^ outer_decl
	var instance := BuilderTarget {
		builder_prop = outer_value
#		^^^^^^^^^^^^ -> prop_decl
#		               ^^^^^^^^^^^ -> outer_decl
		builder_method()
#		^^^^^^^^^^^^^^ -> method_decl
		external_helper()
#		^^^^^^^^^^^^^^ -> helper_decl
	}
