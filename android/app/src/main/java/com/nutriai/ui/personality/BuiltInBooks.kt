package com.nutriai.ui.personality

/** A public-domain book that the reader opens straight from Project Gutenberg. Every id was checked to be that book, in English, with plain text. */
data class CuratedBook(val id: Int, val title: String, val author: String)

data class BookGroup(val name: String, val blurb: String, val books: List<CuratedBook>)

object BuiltInBooks {
    val groups: List<BookGroup> = listOf(
        BookGroup("Mindset and discipline", "Habits, character and staying steady", listOf(
            CuratedBook(4507, "As a Man Thinketh", "James Allen"),
            CuratedBook(935, "Self-Help", "Samuel Smiles"),
            CuratedBook(2541, "Character", "Samuel Smiles"),
            CuratedBook(14418, "Thrift", "Samuel Smiles"),
            CuratedBook(2274, "How to Live on 24 Hours a Day", "Arnold Bennett"),
            CuratedBook(1570, "The Power of Concentration", "William Walker Atkinson"),
            CuratedBook(21291, "Pushing to the Front", "Orison Swett Marden"),
            CuratedBook(8932, "Lessons in Life", "J. G. Holland"),
        )),
        BookGroup("Stoics and wisdom", "Calm, clear thinking", listOf(
            CuratedBook(2680, "Meditations", "Marcus Aurelius"),
            CuratedBook(45109, "The Enchiridion", "Epictetus"),
            CuratedBook(10661, "Discourses of Epictetus (selection)", "Epictetus"),
            CuratedBook(2944, "Essays, First Series (includes Self-Reliance)", "Ralph Waldo Emerson"),
            CuratedBook(205, "Walden", "Henry David Thoreau"),
            CuratedBook(8438, "The Nicomachean Ethics", "Aristotle"),
            CuratedBook(3600, "Essays (complete)", "Michel de Montaigne"),
            CuratedBook(1497, "The Republic", "Plato"),
            CuratedBook(34901, "On Liberty", "John Stuart Mill"),
            CuratedBook(5827, "The Problems of Philosophy", "Bertrand Russell"),
        )),
        BookGroup("Indian and eastern wisdom", "Gita, Tao, strategy and power", listOf(
            CuratedBook(2388, "The Song Celestial (Bhagavad Gita, Edwin Arnold's translation)", "Edwin Arnold"),
            CuratedBook(216, "The Tao Teh King", "Laozi"),
            CuratedBook(132, "The Art of War", "Sun Tzu"),
            CuratedBook(1232, "The Prince", "Niccolò Machiavelli"),
        )),
        BookGroup("Business and money", "How builders earned and managed", listOf(
            CuratedBook(148, "The Autobiography of Benjamin Franklin", "Benjamin Franklin"),
            CuratedBook(43855, "The Way to Wealth", "Benjamin Franklin"),
            CuratedBook(17976, "Autobiography of Andrew Carnegie", "Andrew Carnegie"),
            CuratedBook(7213, "My Life and Work", "Henry Ford"),
            CuratedBook(59844, "The Science of Getting Rich", "Wallace D. Wattles"),
            CuratedBook(8581, "The Art of Money Getting", "P. T. Barnum"),
            CuratedBook(368, "Acres of Diamonds", "Russell H. Conwell"),
            CuratedBook(6435, "The Principles of Scientific Management", "Frederick W. Taylor"),
            CuratedBook(820, "Edison: His Life and Inventions", "Dyer and Martin"),
            CuratedBook(64059, "How They Succeeded", "Orison Swett Marden"),
        )),
        BookGroup("Struggle and success", "Real lives, told plainly", listOf(
            CuratedBook(2376, "Up from Slavery", "Booker T. Washington"),
            CuratedBook(23, "Narrative of the Life of Frederick Douglass", "Frederick Douglass"),
            CuratedBook(1864, "Hero Tales from American History", "Lodge and Roosevelt"),
            CuratedBook(4, "Lincoln's Gettysburg Address", "Abraham Lincoln"),
        )),
        BookGroup("Speaking and stories", "Talk better, think in stories", listOf(
            CuratedBook(16317, "The Art of Public Speaking", "Dale Carnegie and J. B. Esenwein"),
            CuratedBook(21, "Three Hundred Aesop's Fables", "Aesop"),
            CuratedBook(28, "The Fables of Aesop", "Aesop"),
        )),
    )
    val count: Int get() = groups.sumOf { it.books.size }
}
