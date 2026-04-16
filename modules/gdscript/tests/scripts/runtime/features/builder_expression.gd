extends Node

class TestControl extends Control:
	var a := 0
	var b := 0

	func _init(p_a := 0, p_b := 0):
		a = p_a
		b = p_b

class TestResource extends Resource:
	@export var text := ""

func _on_button_ok():
	print("pressed")

func test():
	@warning_ignore("return_value_discarded")
	var label := Label {
		text = "Hello"
		modulate = Color.RED

		Button {
			text = "OK"
			pressed.connect(_on_button_ok)
		}
	}
	print(label.text)
	print(label.modulate == Color.RED)
	print(label.get_child_count())

	var button := label.get_child(0) as Button
	print(button.text)
	button.pressed.emit()

	var control := TestControl(1, 2) {
		visible = false
	}
	print("%d:%d:%s" % [control.a, control.b, str(control.visible).to_lower()])

	var duplicated_resource := TestResource {
		text = "World"
	}.duplicate() as TestResource
	print(duplicated_resource.text)

	var mixed_layout_label := Label { text = "great"
		uppercase = true
	}
	print(mixed_layout_label.text)
	print(str(mixed_layout_label.uppercase).to_lower())

	var container := VBoxContainer {
		Label.new()
	}
	print(container.get_child_count())
	print(container.get_child(0) is Label)

	var empty_container := VBoxContainer {
	}
	print(empty_container.get_child_count())

	label.free()
	control.free()
	mixed_layout_label.free()
	container.free()
	empty_container.free()
