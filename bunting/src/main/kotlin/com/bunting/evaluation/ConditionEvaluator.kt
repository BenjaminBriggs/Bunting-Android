package com.bunting.evaluation

import com.bunting.model.Condition
import com.bunting.model.ConditionOperator
import com.bunting.model.ConditionType

/** Evaluates conditions against a fixed [EvaluationContext]. */
class ConditionEvaluator(
    private val context: EvaluationContext,
    private val customAttributeResolver: CustomAttributeResolver,
) {
    fun evaluate(condition: Condition): Boolean {
        // Fail closed: a condition this SDK couldn't decode never matches. Checking the
        // operator here too keeps custom_attribute (which ignores it) closed.
        if (condition.type == ConditionType.UNRECOGNIZED || condition.operator == ConditionOperator.UNRECOGNIZED) {
            return false
        }
        return evaluateKnown(condition)
    }

    // A condition on a missing context value never matches, whatever its operator,
    // and an empty string counts as missing (see `present`).
    private fun evaluateKnown(condition: Condition): Boolean = when (condition.type) {
        ConditionType.UNRECOGNIZED -> false
        ConditionType.OS_VERSION -> present(context.osVersion)?.let { evaluateVersion(condition, it) } ?: false
        ConditionType.APP_VERSION -> present(context.appVersion)?.let { evaluateVersion(condition, it) } ?: false
        ConditionType.BUILD_NUMBER ->
            present(context.buildNumber)?.let { evaluateNumeric(condition, it.toIntOrNull() ?: 0) } ?: false
        ConditionType.PLATFORM -> present(context.platform)?.let { evaluateList(condition, it) } ?: false
        ConditionType.DEVICE_MODEL -> present(context.deviceModel)?.let { evaluateList(condition, it) } ?: false
        ConditionType.DEVICE_CLASS -> present(context.deviceClass)?.let { evaluateList(condition, it) } ?: false
        ConditionType.REGION -> present(context.region)?.let { evaluateList(condition, it) } ?: false
        ConditionType.LANGUAGE -> present(context.language)?.let { evaluateList(condition, it) } ?: false
        ConditionType.CUSTOM_ATTRIBUTE -> {
            val name = condition.values.firstOrNull()
            when {
                name == null -> false
                EvaluationContext.reservedAttributeNames.contains(name) -> {
                    // Reserved names resolve only from the SDK dictionary; an absent or
                    // empty value is a non-match, never a fallthrough to the app resolver.
                    val reserved = present(context.reservedAttributes[name])
                    if (reserved == null) false else condition.values.drop(1).contains(reserved)
                }
                else -> customAttributeResolver(name)
            }
        }
    }

    /** The context value, or null when it is missing or empty. An empty string is
     *  treated as missing so that `not_in` and `does_not_equals` don't match it, and an
     *  empty version doesn't compare as 0. */
    private fun present(value: String?): String? = value?.takeIf { it.isNotEmpty() }

    fun evaluateAll(conditions: List<Condition>): Boolean = conditions.all { evaluate(it) }

    // MARK: version comparison

    private fun evaluateVersion(condition: Condition, contextValue: String): Boolean {
        val ctx = parseVersion(contextValue)
        fun target() = parseVersion(condition.values.firstOrNull() ?: "")
        return when (condition.operator) {
            ConditionOperator.EQUALS -> compareVersions(ctx, target()) == 0
            ConditionOperator.DOES_NOT_EQUALS -> compareVersions(ctx, target()) != 0
            ConditionOperator.GREATER_THAN -> compareVersions(ctx, target()) > 0
            ConditionOperator.GREATER_THAN_OR_EQUAL -> compareVersions(ctx, target()) >= 0
            ConditionOperator.LESS_THAN -> compareVersions(ctx, target()) < 0
            ConditionOperator.LESS_THAN_OR_EQUAL -> compareVersions(ctx, target()) <= 0
            ConditionOperator.BETWEEN ->
                if (condition.values.size != 2) false
                else compareVersions(ctx, parseVersion(condition.values[0])) >= 0 &&
                    compareVersions(ctx, parseVersion(condition.values[1])) <= 0
            else -> false
        }
    }

    private fun parseVersion(v: String): List<Int> =
        v.split(Regex("[^0-9]+")).filter { it.isNotEmpty() }.mapNotNull { it.toIntOrNull() }

    private fun compareVersions(lhs: List<Int>, rhs: List<Int>): Int {
        val n = maxOf(lhs.size, rhs.size)
        for (i in 0 until n) {
            val l = if (i < lhs.size) lhs[i] else 0
            val r = if (i < rhs.size) rhs[i] else 0
            if (l < r) return -1
            if (l > r) return 1
        }
        return 0
    }

    // MARK: numeric comparison

    private fun evaluateNumeric(condition: Condition, contextValue: Int): Boolean {
        fun target() = condition.values.firstOrNull()?.toIntOrNull()
        return when (condition.operator) {
            ConditionOperator.EQUALS -> target()?.let { contextValue == it } ?: false
            ConditionOperator.DOES_NOT_EQUALS -> target()?.let { contextValue != it } ?: false
            ConditionOperator.GREATER_THAN -> target()?.let { contextValue > it } ?: false
            ConditionOperator.GREATER_THAN_OR_EQUAL -> target()?.let { contextValue >= it } ?: false
            ConditionOperator.LESS_THAN -> target()?.let { contextValue < it } ?: false
            ConditionOperator.LESS_THAN_OR_EQUAL -> target()?.let { contextValue <= it } ?: false
            ConditionOperator.BETWEEN -> {
                val min = condition.values.getOrNull(0)?.toIntOrNull()
                val max = condition.values.getOrNull(1)?.toIntOrNull()
                if (condition.values.size == 2 && min != null && max != null) contextValue in min..max else false
            }
            else -> false
        }
    }

    // MARK: list comparison

    private fun evaluateList(condition: Condition, contextValue: String): Boolean = when (condition.operator) {
        ConditionOperator.IN -> condition.values.contains(contextValue)
        ConditionOperator.NOT_IN -> condition.values.contains(contextValue) == false
        else -> false
    }
}
