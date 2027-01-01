package nl.rensjaspers.kijkkast.data

import nl.rensjaspers.kijkkast.domain.TvSchedule

class ScheduleRules : PreferenceRules<TvSchedule> {
    override fun createDefault(): TvSchedule = TvSchedule()

    override fun repair(stored: TvSchedule): TvSchedule = stored.repair()

    override fun merge(local: TvSchedule, base: TvSchedule, remote: TvSchedule): TvSchedule = local.rebase(base, remote)
}
