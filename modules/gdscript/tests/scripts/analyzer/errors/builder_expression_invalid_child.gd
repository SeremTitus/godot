extends RefCounted

class Parent:
	func add_child(child: int):
		pass

func test():
	var _instance = Parent {
		RefCounted {}
	}
