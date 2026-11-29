// Démonstration 8 : hook d'arrêt d'Open Code, chargé depuis .opencode/plugins/.
// Quand la session n'a plus rien à faire, lance .claude/hooks/build-vert.sh (juge, puis exécution à blanc).
// Si le script sort en code 2, son stderr revient à l'agent de code par un message synthétique,
// qui relance la session. Huit relances consécutives au plus, comme le plafond de Claude Code.
// Hook experimental.idle : non documenté en v2.2.5, employé par le plugin intégré de suivi d'objectif.
import { Plugin } from "@opencode/plugin"
import { execFile } from "node:child_process"

const PLAFOND = 8

export default Plugin.define({
  id: "build-vert",
  async setup(ctx) {
    const relances = new Map()
    // Appel asynchrone : le script dure jusqu'à 50 s et ne doit pas bloquer Open Code.
    const controler = () =>
      new Promise((fini) =>
        execFile(".claude/hooks/build-vert.sh", { cwd: ctx.location.directory, timeout: 600_000 },
          (erreur, _sortie, stderr) => fini({ code: erreur ? erreur.code : 0, stderr })))

    await ctx.session.hook("experimental.idle", async (event) => {
      const r = await controler()
      const n = relances.get(event.sessionID) ?? 0
      if (r.code !== 2 || n >= PLAFOND) {
        relances.delete(event.sessionID)
        return
      }
      relances.set(event.sessionID, n + 1)
      await ctx.session.synthetic({ sessionID: event.sessionID, text: r.stderr })
    })
  },
})
