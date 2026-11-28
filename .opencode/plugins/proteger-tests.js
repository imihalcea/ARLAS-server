// Démonstration 5 : refuse toute écriture sous arlas-tests/ pendant le refactoring.
// Plugin Open Code v2 : chargé depuis .opencode/plugins/, hook evaluate des permissions.
import { Plugin } from "@opencode/plugin"

export default Plugin.define({
  id: "proteger-tests",
  async setup(ctx) {
    await ctx.permission.hook("evaluate", (event) => {
      if (event.action !== "edit") return
      if (!event.resources.some((r) => r.startsWith("arlas-tests/"))) return
      event.effect = "deny"
      event.message = "arlas-tests est figé pendant le refactoring" // renvoyé à l'agent
    })
  },
})
