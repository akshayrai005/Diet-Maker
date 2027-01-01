/** How to react: a situation, a three-part formula and the exact words. One a day. */
export interface Situation { emoji: string; title: string; formula: string; example: string }

export const SITUATIONS: Situation[] = [
  {"emoji": "🙅", "title": "Say no to extra work", "formula": "Yes, and / here is what I would move / which is the priority?", "example": "I can take it. To do it well I would need to move the vendor report to next week. Which one matters more to you?"},
  {"emoji": "🗣️", "title": "Disagree in a meeting", "formula": "Agree with the goal / state the concern as a risk / offer a next step", "example": "I see why we want this. My concern is the migration. Could we try one client first?"},
  {"emoji": "📈", "title": "Ask for promotion or a raise", "formula": "Evidence (numbers) / the ask / what is missing", "example": "In the last 6 months I delivered A and B and cut report time by 80%. I would like to be considered for the next level. What is still missing?"},
  {"emoji": "🛠️", "title": "Give feedback to a colleague", "formula": "Situation / impact / request / ask for their view", "example": "In yesterday's review the numbers were late, which delayed the client. Can we agree on a Monday deadline? How does that sound?"},
  {"emoji": "💞", "title": "Tell your girlfriend you are unhappy", "formula": "Appreciation / I feel when / I would prefer / can we try", "example": "I love spending time with you. I felt a bit ignored when you were on the phone at dinner. Could we keep dinner phone-free?"},
  {"emoji": "🙇", "title": "Repair after being too blunt", "formula": "Own it / what you meant / what you will do", "example": "I was too harsh earlier, I am sorry. What I meant was I am worried about the money. Can we look at it together tonight?"},
  {"emoji": "🏡", "title": "Decline a family request politely", "formula": "Thanks / clear no / alternative", "example": "Thank you for asking. I cannot come this weekend. I will visit next month and call you on Sunday."},
  {"emoji": "🍜", "title": "Disagree about a small plan (food, place)", "formula": "Thanks / I would prefer / alternative", "example": "Thanks for planning. I would prefer somewhere quieter. How about the cafe nearby?"},
  {"emoji": "✋", "title": "Someone interrupts you", "formula": "Pause / name it calmly / finish your point", "example": "One moment, let me finish this point, then I would like to hear yours."},
  {"emoji": "🏆", "title": "Someone takes credit for your work", "formula": "Own your part / say it with facts / keep it light", "example": "Yes, I built the reporting part. Happy to walk everyone through how it works."},
  {"emoji": "🕔", "title": "Your boss adds work at the end of the day", "formula": "Agree to help / state your limit / offer a time", "example": "I can do it. I am finishing the client file tonight. Can I send it by ten tomorrow morning?"},
  {"emoji": "⚖️", "title": "You are blamed unfairly", "formula": "Stay calm / timeline and facts / what happens next", "example": "Here is the timeline as I know it: the file came Tuesday and I sent it Wednesday. Let us check where it got held up."},
  {"emoji": "🤫", "title": "Someone gossips to you", "formula": "Do not add / one neutral line / change the topic", "example": "I do not know the full story. How is the new project going?"},
  {"emoji": "🙅‍♂️", "title": "Someone dismisses your idea", "formula": "Pause / ask for the concern / offer a smaller version", "example": "I would like to understand the concern. If cost is the issue, I can show a smaller version first."},
];
