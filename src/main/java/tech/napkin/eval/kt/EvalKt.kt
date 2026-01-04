package tech.napkin.eval.kt

import net.minecraft.client.Minecraft
import net.minecraft.command.CommandBase
import net.minecraft.command.ICommandSender
import net.minecraft.util.ChatComponentText
import net.minecraftforge.client.ClientCommandHandler
import net.minecraftforge.fml.common.Mod
import net.minecraftforge.fml.common.event.FMLInitializationEvent
import org.apache.logging.log4j.LogManager
import org.jetbrains.kotlin.script.jsr223.KotlinJsr223JvmLocalScriptEngineFactory
import tech.napkin.eval.kt.EvalContext.Companion.COMPANION_NAME
import javax.script.ScriptException
import kotlin.collections.iterator
import kotlin.reflect.KClass

@Mod(modid = "eval_kt")
class EvalKt {
	@Mod.EventHandler
	fun init(event: FMLInitializationEvent) {
		ClientCommandHandler.instance.registerCommand(EvalCommand())
		ClientCommandHandler.instance.registerCommand(DefineCommand())
		ClientCommandHandler.instance.registerCommand(ResetCommand())
	}
}

class EvalCommand : CommandBase() {
	override fun getCommandName() = "kt"
	override fun getRequiredPermissionLevel() = 0
	override fun getCommandUsage(sender: ICommandSender?) = "/kt <code>"

	override fun processCommand(
		sender: ICommandSender,
		args: Array<String>
	) {
		val code = args.joinToString(" ")
		val ctx = EvalContext(sender)
		ctx.reply("[${ctx.num}] <- $code")

		val result = ctx.eval(code)

//		EvalContext.results[ctx.num] = result to if (result == null) Nothing/*?*/::class else result::class
//		EvalContext.resultsRaw.appendLine("val _${ctx.num} = " +
//				"$COMPANION_NAME.results[${ctx.num}] as " +
//				if (result == null) "Nothing?" else
//					"`" + (result::class.qualifiedName?.replace(".", "`.`") ?: "Any") + "`"
//		)

		if (result != Unit)
			ctx.reply("[${ctx.num}] -> $result")
	}
}

class EvalContext(private val sender: ICommandSender, private val saveState: Boolean = true) {
	val num = if (saveState) ++invocations else invocations
	val mc = Minecraft.getMinecraft()!!
	val world = mc.theWorld!!
	val logger = LogManager.getLogger("/kt")!!
	val engine = Companion.engine

	fun reply(message: String) {
		sender.addChatMessage(ChatComponentText(message))
	}

	fun compile(code: String): (EvalContext.() -> Any?)? {
		val script = variablesRaw.toString() + resultsRaw.toString() +
				(if (num <= 1) "" else "val _0 = _${num - 1}\n") + """ 
			run<$CTX_NAME.() -> Any?>{{
			$code
			}}
			""".trimIndent()
		logger.info("Compiling script: \n$script")
		return try {
			@Suppress("UNCHECKED_CAST")
			EvalContext.engine.eval(script) as (EvalContext.() -> Any?)
		} catch (e: ScriptException) {
			reply(if (saveState) "[${num}] !!!!!! ${e.message}" else e.message ?: "null")
			logger.error("Error compiling script:", e)
			if (saveState) invocations--
			null
		}
	}

	fun eval(code: String): Any? {
		val compiled = compile(code) ?: return Unit

		val result = try {
			compiled(this)
		} catch (e: Exception) {
			reply("[${num}] ?? ${e.message}")
			logger.error("Error executing script:", e)
			if (saveState) invocations--
			Unit
		}

		results[num] = result to if (result == null) Nothing/*?*/::class else result::class
		resultsRaw.appendLine("val _${num} = " +
				"$COMPANION_NAME.results[${num}]!!.first as " +
				if (result == null) "Nothing?" else "`" + (result::class.qualifiedName?.replace(".", "`.`") ?: "Any") + "`"
		)

		return result
	}


	companion object {
		val engine = KotlinJsr223JvmLocalScriptEngineFactory().scriptEngine
		val results: MutableMap<Int, Pair<*, KClass<*>>> = mutableMapOf()
		/** Cache so we don't have to completely rebuild this string every time */
		val resultsRaw = StringBuilder()
		val variables: MutableMap<String, Pair<*, KClass<*>>> = mutableMapOf()
		val variablesRaw = StringBuilder()
		var invocations = 0
		
		const val CTX_NAME = "tech.napkin.eval.kt.EvalContext"
		const val COMPANION_NAME = "$CTX_NAME.Companion"

		fun buildVariablesRaw() {
			if (variablesRaw.isNotEmpty()) return

			for ((varName, pair) in variables) {
				val (value, klass) = pair

				variablesRaw.appendLine("val `$varName` = " +
						"$COMPANION_NAME.variables[\"\"\"${varName}\"\"\"]!!.first as " +
						if (value == null) "Nothing?" else "`" + (klass.qualifiedName?.replace(".", "`.`") ?: "Any") + "`"
				)

			}
		}
	}
}

class DefineCommand : CommandBase() {
	override fun getCommandName() = "ktdef"
	override fun getRequiredPermissionLevel() = 0
	override fun getCommandUsage(sender: ICommandSender) = "/ktdef <var> [expr]"

	override fun processCommand(
		sender: ICommandSender,
		args: Array<String>
	) {
		if (args.isEmpty()) {
			sender.addChatMessage(ChatComponentText("\u00A7cktdef requires at least 1 argument"))
		} else if (args.size == 1) {
			val varName = args[0]
			if (EvalContext.variables.remove(varName) == null) {
				sender.addChatMessage(ChatComponentText("\u00A7cNot found: `$varName`"))
			} else { // success
				sender.addChatMessage(ChatComponentText("Cleared `$varName`"))
				EvalContext.variablesRaw.clear()
			}
		} else {
			val varName = args[0]
			val value = args.slice(1 until args.size).joinToString(" ")
			val ctx = EvalContext(sender, false)
			ctx.reply("<- val `$varName` = $value")
			val compiled = ctx.compile(value) ?: return
			val result = try {
				compiled(ctx)
			} catch (e: Exception) {
				ctx.reply(e.message ?: "null")
				ctx.logger.error("Error executing script:", e)
				// Unit
			}
			if (result != Unit) {
				ctx.reply("-> $result")
				EvalContext.buildVariablesRaw()
				EvalContext.variables[varName] = result to if (result == null) Nothing/*?*/::class else result::class
				EvalContext.variablesRaw.appendLine("val `$varName` = " +
						"$COMPANION_NAME.variables[\"\"\"${varName}\"\"\"]!!.first as " +
						if (result == null) "Nothing?" else "`" + (result::class.qualifiedName?.replace(".", "`.`") ?: "Any") + "`"
				)
			}
		}
	}
}

class ResetCommand : CommandBase() {
	override fun getCommandName() = "ktreset"
	override fun getRequiredPermissionLevel() = 0
	override fun getCommandUsage(sender: ICommandSender) = "/ktreset"

	override fun processCommand(sender: ICommandSender, args: Array<String>) = if (args.isNotEmpty())
		sender.addChatMessage(ChatComponentText("\u00A7cktreset takes no arguments"))
	else EvalContext.run {
		invocations = 0
		resultsRaw.clear()
		results.clear()
		variablesRaw.clear()
		variables.clear()
	}
}
