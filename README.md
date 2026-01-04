# eval.kt
Evaluate Kotlin expressions in commands

* `/kt <code>` - evaluate `<code>` as Kotlin. Like IPython, each expression is saved as a number and each
result is available as a variable in the future. Special variable `_0` for result of previous expression.
* `/ktdef <variable> [expr]` - assign `[expr]` to `<variable>` to be used in future expressions.
Provide no expression to reset
* `/ktreset` - reset context

### Example
`/ktdef str "Hello, World!"`  
`/kt reply(str)`  
`/kt 1 + 2`: `[2] -> 3`  
`/kt 3 times 4`: `[3] -> 12`  
`/kt _2 + _0`: `[4] -> 15`
