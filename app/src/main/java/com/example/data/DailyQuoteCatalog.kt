package com.example.data

import java.util.Calendar

data class DailyQuote(
  val primaryText: String,
  val secondaryText: String? = null,
  val author: String? = null,
)

object DailyQuoteCatalog {
  val quotes: List<DailyQuote> =
    listOf(
      DailyQuote(
        primaryText = "Less is more.",
        secondaryText = "少即是多。",
        author = "Ludwig Mies van der Rohe",
      ),
      DailyQuote(
        primaryText = "山高路远，看世界，也找自己。",
      ),
      DailyQuote(
        primaryText = "Simplicity is the ultimate sophistication.",
        secondaryText = "至繁归于至简。",
        author = "Leonardo da Vinci",
      ),
      DailyQuote(
        primaryText = "行到水穷处，坐看云起时。",
        author = "王维",
      ),
      DailyQuote(
        primaryText = "In the midst of winter, I found there was, within me, an invincible summer.",
        secondaryText = "在隆冬，我终于知道，我身上有一个不可战胜的夏天。",
        author = "Albert Camus",
      ),
      DailyQuote(
        primaryText = "The details are not the details. They make the design.",
        author = "Charles Eames",
      ),
      DailyQuote(
        primaryText = "知足且上进，温柔而坚定。",
      ),
      DailyQuote(
        primaryText = "We are all in the gutter, but some of us are looking at the stars.",
        secondaryText = "我们都在阴沟里，但仍有人仰望星空。",
        author = "Oscar Wilde",
      ),
      DailyQuote(
        primaryText = "世界喧嚣，保持自己的节奏就好。",
      ),
      DailyQuote(
        primaryText = "Stay hungry, stay foolish.",
        secondaryText = "求知若饥，虚心若愚。",
        author = "Whole Earth Catalog",
      ),
      DailyQuote(
        primaryText = "Not all those who wander are lost.",
        secondaryText = "并非所有流浪者都迷失了方向。",
        author = "J.R.R. Tolkien",
      ),
      DailyQuote(
        primaryText = "热爱可抵岁月漫长。",
      ),
      DailyQuote(
        primaryText = "Perfection is achieved, not when there is nothing more to add, but when there is nothing left to take away.",
        secondaryText = "完美不是无以复加，而是无可删减。",
        author = "Antoine de Saint-Exupéry",
      ),
      DailyQuote(
        primaryText = "Make it simple, but significant.",
      ),
      DailyQuote(
        primaryText = "且停且忘且随风，且行且看且从容。",
      ),
      DailyQuote(
        primaryText = "Let life be beautiful like summer flowers and death like autumn leaves.",
        secondaryText = "生如夏花之绚烂，死如秋叶之静美。",
        author = "Rabindranath Tagore",
      ),
      DailyQuote(
        primaryText = "满地都是六便士，他却抬头看见了月亮。",
        author = "毛姆《月亮与六便士》",
      ),
      DailyQuote(
        primaryText = "Breathe. It's just a bad day, not a bad life.",
      ),
      DailyQuote(
        primaryText = "万物皆有裂痕，那是光照进来的地方。",
        author = "Leonard Cohen",
      ),
      DailyQuote(
        primaryText = "No snowflake in an avalanche ever feels responsible.",
        secondaryText = "雪崩时，没有一片雪花觉得自己有责任。",
        author = "Stanisław Jerzy Lec",
      ),
      DailyQuote(
        primaryText = "心有山海，静而不争。",
      ),
      DailyQuote(
        primaryText = "Quiet minds cannot be perplexed or frightened.",
        author = "Robert Louis Stevenson",
      ),
      DailyQuote(
        primaryText = "风起于青萍之末，浪成于微澜之间。",
        author = "宋玉",
      ),
      DailyQuote(
        primaryText = "Everything you can imagine is real.",
        author = "Pablo Picasso",
      ),
      DailyQuote(
        primaryText = "慢慢来，谁还没有一个努力的过程。",
      ),
      DailyQuote(
        primaryText = "Good things take time.",
      ),
      DailyQuote(
        primaryText = "凡是过往，皆为序章。",
        author = "William Shakespeare",
      ),
      DailyQuote(
        primaryText = "Light tomorrow with today.",
        author = "Elizabeth Barrett Browning",
      ),
      DailyQuote(
        primaryText = "与其追逐光芒，不如成为自己的光。",
      ),
      DailyQuote(
        primaryText = "Be gentle with yourself; you're doing the best you can.",
      ),
    )

  fun quoteForToday(offsetDays: Int = 0): DailyQuote {
    val calendar = Calendar.getInstance()
    val daySeed = calendar.get(Calendar.YEAR) * 366 + calendar.get(Calendar.DAY_OF_YEAR) + offsetDays
    val index = ((daySeed % quotes.size) + quotes.size) % quotes.size
    return quotes[index]
  }
}
