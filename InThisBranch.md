# In this branch

Add a new GDScript expression form for class/meta-type construction:

- `TypePath { ... }`
- `TypePath(arg1, arg2) { ... }`

The expression returns the constructed instance.

The block body is a restricted receiver-relative DSL:

- `prop = expr`
- `prop.subprop = expr`
- `method(args)`
- `prop.method(args)`
- `nested ChildType { ... } or ChildType(args) { ... }`

Nested builder items auto-call `add_child(child)` only when the current receiver exposes a compatible `add_child` first parameter.

```gdscript

Label {
    text = "Hello"
    color = RED

    Button {
        text = "OK"
        pressed.connect( _on_ok)
    }
}

```
