package com.chulo.kaching.logic

/**
 * Language Filter for category classification.
 * Maps common Vietnamese and English words/phrases to specific categories.
 * Used as a fallback when AI/TFLite returns "undefined".
 */
object LanguageFilter {

    /**
     * Map of Vietnamese keywords (without diacritics) to category IDs.
     * Key: lowercase Vietnamese word/phrase
     * Value: category ID
     */
    private val vietnameseKeywordCategoryMap: Map<String, String> = mapOf(
        // Transport - Vận chuyển
        "đổ xăng" to "transport",
        "xăng" to "transport",
        "grab" to "transport",
        "uber" to "transport",
        "taxi" to "transport",
        "xe buýt" to "transport",
        "xe bus" to "transport",
        "gửi xe" to "transport",
        "bãi xe" to "transport",
        "vé xe" to "transport",
        "tàu" to "transport",
        "metro" to "transport",
        "phí cầu đường" to "transport",
        "toll" to "transport",
        "gojek" to "transport",
        "be" to "transport",
        "xeom" to "transport",
        "xe ôm" to "transport",
        // Vietnamese without diacritics
        "do xang" to "transport",
        "xang" to "transport",
        "xe buyt" to "transport",
        "gui xe" to "transport",
        "bai xe" to "transport",
        "ve xe" to "transport",
        "tau" to "transport",
        "phi cau duong" to "transport",
        "xe om" to "transport",

        // Dining - Ăn uống
        "ăn sáng" to "dining",
        "ăn trưa" to "dining",
        "ăn tối" to "dining",
        "cà phê" to "dining",
        "cafe" to "dining",
        "coffee" to "dining",
        "trà sữa" to "dining",
        "bún" to "dining",
        "phở" to "dining",
        "cơm" to "dining",
        "mì" to "dining",
        "bánh mì" to "dining",
        "nhậu" to "dining",
        "beer" to "dining",
        "bia" to "dining",
        "quán" to "dining",
        "nhà hàng" to "dining",
        "restaurant" to "dining",
        "delivery" to "dining",
        "giao đồ ăn" to "dining",
        "shopeefood" to "dining",
        "grabfood" to "dining",
        "baemin" to "dining",
        "loship" to "dining",
        "nowfood" to "dining",
        // Vietnamese without diacritics
        "an sang" to "dining",
        "an trua" to "dining",
        "an toi" to "dining",
        "ca phe" to "dining",
        "tra sua" to "dining",
        "bun" to "dining",
        "pho" to "dining",
        "com" to "dining",
        "mi" to "dining",
        "banh mi" to "dining",
        "nhau" to "dining",
        "quan" to "dining",
        "nha hang" to "dining",
        "giao do an" to "dining",

        // Supermarket - Siêu thị
        "siêu thị" to "supermarket",
        "chợ" to "supermarket",
        "thực phẩm" to "supermarket",
        "rau" to "supermarket",
        "thịt" to "supermarket",
        "cá" to "supermarket",
        "trứng" to "supermarket",
        "gạo" to "supermarket",
        "vinmart" to "supermarket",
        "coopmart" to "supermarket",
        "big c" to "supermarket",
        "lotte" to "supermarket",
        "bách hóa xanh" to "supermarket",
        "mini stop" to "supermarket",
        "familymart" to "supermarket",
        "circle k" to "supermarket",
        "7eleven" to "supermarket",
        "gs25" to "supermarket",
        // Vietnamese without diacritics
        "sieu thi" to "supermarket",
        "cho" to "supermarket",
        "thuc pham" to "supermarket",
        "thit" to "supermarket",
        "ca" to "supermarket",
        "trung" to "supermarket",
        "gao" to "supermarket",
        "bach hoa xanh" to "supermarket",

        // Shopping - Mua sắm
        "mua" to "shopping",
        "shopping" to "shopping",
        "shopee" to "shopping",
        "lazada" to "shopping",
        "tiki" to "shopping",
        "sendo" to "shopping",
        "quần áo" to "shopping",
        "giày" to "shopping",
        "túi xách" to "shopping",
        "thời trang" to "shopping",
        "đồ điện tử" to "shopping",
        // Vietnamese without diacritics
        "quan ao" to "shopping",
        "giay" to "shopping",
        "tui xach" to "shopping",
        "thoi trang" to "shopping",
        "do dien tu" to "shopping",

        // Entertainment - Giải trí
        "phim" to "entertainment",
        "cgv" to "entertainment",
        "lotte cinema" to "entertainment",
        "galaxy" to "entertainment",
        "karaoke" to "entertainment",
        "game" to "entertainment",
        "chơi game" to "entertainment",
        "concert" to "entertainment",
        "show" to "entertainment",
        "du lịch" to "entertainment",
        "vé" to "entertainment",
        "netflix" to "entertainment",
        "spotify" to "entertainment",
        "youtube premium" to "entertainment",
        // Vietnamese without diacritics
        "choi game" to "entertainment",
        "du lich" to "entertainment",
        "ve" to "entertainment",

        // Health - Sức khỏe
        "thuốc" to "health",
        "bệnh viện" to "health",
        "khám bệnh" to "health",
        "bác sĩ" to "health",
        "phòng khám" to "health",
        "nhà thuốc" to "health",
        "pharmacy" to "health",
        "gym" to "health",
        "thể dục" to "health",
        "yoga" to "health",
        "fitness" to "health",
        "bảo hiểm y tế" to "health",
        // Vietnamese without diacritics
        "thuoc" to "health",
        "benh vien" to "health",
        "kham benh" to "health",
        "bac si" to "health",
        "phong kham" to "health",
        "nha thuoc" to "health",
        "the duc" to "health",
        "bao hiem y te" to "health",

        // Beauty - Làm đẹp
        "tóc" to "beauty",
        "cắt tóc" to "beauty",
        "salon" to "beauty",
        "spa" to "beauty",
        "mỹ phẩm" to "beauty",
        "skincare" to "beauty",
        "makeup" to "beauty",
        "nails" to "beauty",
        "nail" to "beauty",
        "làm móng" to "beauty",
        // Vietnamese without diacritics
        "toc" to "beauty",
        "cat toc" to "beauty",
        "my pham" to "beauty",
        "lam mong" to "beauty",

        // Bills - Hóa đơn
        "điện" to "bills",
        "tiền điện" to "bills",
        "nước" to "bills",
        "tiền nước" to "bills",
        "internet" to "bills",
        "wifi" to "bills",
        "điện thoại" to "bills",
        "cước" to "bills",
        "viettel" to "bills",
        "mobifone" to "bills",
        "vinaphone" to "bills",
        "fpt" to "bills",
        "vnpt" to "bills",
        // Vietnamese without diacritics
        "dien" to "bills",
        "tien dien" to "bills",
        "nuoc" to "bills",
        "tien nuoc" to "bills",
        "dien thoai" to "bills",
        "cuoc" to "bills",

        // Housing - Nhà ở
        "tiền nhà" to "housing",
        "thuê nhà" to "housing",
        "thuê phòng" to "housing",
        "tiền trọ" to "housing",
        "phòng trọ" to "housing",
        "chung cư" to "housing",
        "sửa nhà" to "housing",
        "nội thất" to "housing",
        "đồ gia dụng" to "housing",
        // Vietnamese without diacritics
        "tien nha" to "housing",
        "thue nha" to "housing",
        "thue phong" to "housing",
        "tien tro" to "housing",
        "phong tro" to "housing",
        "chung cu" to "housing",
        "sua nha" to "housing",
        "noi that" to "housing",
        "do gia dung" to "housing",

        // Education - Giáo dục
        "học phí" to "education",
        "học" to "education",
        "sách" to "education",
        "khóa học" to "education",
        "lớp học" to "education",
        "trường" to "education",
        "đại học" to "education",
        "tiếng anh" to "education",
        "ielts" to "education",
        "toeic" to "education",
        "thầy" to "education",
        "cô giáo" to "education",
        "gia sư" to "education",
        // Vietnamese without diacritics
        "hoc phi" to "education",
        "hoc" to "education",
        "sach" to "education",
        "khoa hoc" to "education",
        "lop hoc" to "education",
        "truong" to "education",
        "dai hoc" to "education",
        "tieng anh" to "education",
        "thay" to "education",
        "co giao" to "education",
        "gia su" to "education",

        // Family - Gia đình
        "gia đình" to "family",
        "bố mẹ" to "family",
        "con cái" to "family",
        "trẻ em" to "family",
        "em bé" to "family",
        "biếu" to "family",
        "tặng" to "family",
        "quà" to "family",
        "lì xì" to "family",
        // Vietnamese without diacritics
        "gia dinh" to "family",
        "bo me" to "family",
        "con cai" to "family",
        "tre em" to "family",
        "em be" to "family",
        "bieu" to "family",
        "tang" to "family",
        "qua" to "family",
        "li xi" to "family",

        // Charity - Từ thiện
        "từ thiện" to "charity",
        "quyên góp" to "charity",
        "ủng hộ" to "charity",
        "donate" to "charity",
        // Vietnamese without diacritics
        "tu thien" to "charity",
        "quyen gop" to "charity",
        "ung ho" to "charity",

        // Invest - Đầu tư
        "đầu tư" to "invest",
        "cổ phiếu" to "invest",
        "chứng khoán" to "invest",
        "bitcoin" to "invest",
        "crypto" to "invest",
        "tiết kiệm" to "invest",
        "gửi ngân hàng" to "invest",
        // Vietnamese without diacritics
        "dau tu" to "invest",
        "co phieu" to "invest",
        "chung khoan" to "invest",
        "tiet kiem" to "invest",
        "gui ngan hang" to "invest",

        // Income categories
        "lương" to "salary",
        "nhận lương" to "salary",
        "trả lương" to "salary",
        "thưởng" to "bonus",
        "tiền thưởng" to "bonus",
        "kinh doanh" to "business",
        "bán hàng" to "business",
        "thu nhập" to "profit",
        "lợi nhuận" to "profit",
        "trợ cấp" to "subsidy",
        "phụ cấp" to "subsidy",
        "thu nợ" to "debt_collect",
        "đòi nợ" to "debt_collect",
        "trả nợ" to "debt_collect",
        // Vietnamese without diacritics
        "luong" to "salary",
        "nhan luong" to "salary",
        "tra luong" to "salary",
        "thuong" to "bonus",
        "tien thuong" to "bonus",
        "kinh doanh" to "business",
        "ban hang" to "business",
        "thu nhap" to "profit",
        "loi nhuan" to "profit",
        "tro cap" to "subsidy",
        "phu cap" to "subsidy",
        "thu no" to "debt_collect",
        "doi no" to "debt_collect",
        "tra no" to "debt_collect"
    )

    /**
     * Map of English keywords to category IDs.
     * Key: lowercase English word/phrase
     * Value: category ID
     */
    private val englishKeywordCategoryMap: Map<String, String> = mapOf(
        // Transport
        "gas" to "transport",
        "fuel" to "transport",
        "petrol" to "transport",
        "gasoline" to "transport",
        "grab" to "transport",
        "uber" to "transport",
        "taxi" to "transport",
        "bus" to "transport",
        "train" to "transport",
        "metro" to "transport",
        "subway" to "transport",
        "parking" to "transport",
        "toll" to "transport",
        "flight" to "transport",
        "airline" to "transport",
        "car rental" to "transport",
        "ride" to "transport",
        "lyft" to "transport",
        "transport" to "transport",

        // Dining
        "breakfast" to "dining",
        "lunch" to "dining",
        "dinner" to "dining",
        "coffee" to "dining",
        "cafe" to "dining",
        "restaurant" to "dining",
        "food" to "dining",
        "meal" to "dining",
        "pizza" to "dining",
        "burger" to "dining",
        "sushi" to "dining",
        "delivery" to "dining",
        "takeout" to "dining",
        "takeaway" to "dining",
        "doordash" to "dining",
        "ubereats" to "dining",
        "grubhub" to "dining",
        "postmates" to "dining",
        "mcdonalds" to "dining",
        "starbucks" to "dining",
        "kfc" to "dining",
        "subway" to "dining",
        "snack" to "dining",
        "drinks" to "dining",
        "bar" to "dining",
        "pub" to "dining",
        "dining" to "dining",

        // Supermarket
        "supermarket" to "supermarket",
        "grocery" to "supermarket",
        "groceries" to "supermarket",
        "walmart" to "supermarket",
        "costco" to "supermarket",
        "target" to "supermarket",
        "aldi" to "supermarket",
        "lidl" to "supermarket",
        "kroger" to "supermarket",
        "whole foods" to "supermarket",
        "trader joes" to "supermarket",
        "vegetables" to "supermarket",
        "meat" to "supermarket",
        "fish" to "supermarket",
        "eggs" to "supermarket",
        "milk" to "supermarket",
        "bread" to "supermarket",
        "fruits" to "supermarket",

        // Shopping
        "shopping" to "shopping",
        "amazon" to "shopping",
        "ebay" to "shopping",
        "clothes" to "shopping",
        "clothing" to "shopping",
        "shoes" to "shopping",
        "bag" to "shopping",
        "fashion" to "shopping",
        "electronics" to "shopping",
        "gadgets" to "shopping",
        "apple store" to "shopping",
        "best buy" to "shopping",
        "mall" to "shopping",
        "online shopping" to "shopping",

        // Entertainment
        "movie" to "entertainment",
        "cinema" to "entertainment",
        "theater" to "entertainment",
        "theatre" to "entertainment",
        "netflix" to "entertainment",
        "spotify" to "entertainment",
        "hulu" to "entertainment",
        "disney" to "entertainment",
        "hbo" to "entertainment",
        "youtube" to "entertainment",
        "concert" to "entertainment",
        "show" to "entertainment",
        "game" to "entertainment",
        "gaming" to "entertainment",
        "playstation" to "entertainment",
        "xbox" to "entertainment",
        "steam" to "entertainment",
        "travel" to "entertainment",
        "vacation" to "entertainment",
        "holiday" to "entertainment",
        "trip" to "entertainment",
        "hotel" to "entertainment",
        "airbnb" to "entertainment",
        "ticket" to "entertainment",
        "amusement" to "entertainment",
        "theme park" to "entertainment",
        "entertainment" to "entertainment",

        // Health
        "medicine" to "health",
        "pharmacy" to "health",
        "drugstore" to "health",
        "hospital" to "health",
        "doctor" to "health",
        "clinic" to "health",
        "medical" to "health",
        "health" to "health",
        "gym" to "health",
        "fitness" to "health",
        "workout" to "health",
        "exercise" to "health",
        "yoga" to "health",
        "pilates" to "health",
        "dental" to "health",
        "dentist" to "health",
        "optician" to "health",
        "therapy" to "health",
        "insurance" to "health",

        // Beauty
        "haircut" to "beauty",
        "salon" to "beauty",
        "spa" to "beauty",
        "beauty" to "beauty",
        "cosmetics" to "beauty",
        "makeup" to "beauty",
        "skincare" to "beauty",
        "nails" to "beauty",
        "manicure" to "beauty",
        "pedicure" to "beauty",
        "hair" to "beauty",
        "barber" to "beauty",
        "beauty" to "beauty",

        // Bills
        "electricity" to "bills",
        "electric bill" to "bills",
        "water bill" to "bills",
        "gas bill" to "bills",
        "internet" to "bills",
        "wifi" to "bills",
        "phone bill" to "bills",
        "mobile" to "bills",
        "utility" to "bills",
        "utilities" to "bills",
        "cable" to "bills",
        "subscription" to "bills",
        "bills" to "bills",

        // Housing
        "rent" to "housing",
        "mortgage" to "housing",
        "apartment" to "housing",
        "house" to "housing",
        "furniture" to "housing",
        "home" to "housing",
        "repair" to "housing",
        "maintenance" to "housing",
        "renovation" to "housing",
        "appliance" to "housing",
        "ikea" to "housing",
        "housing" to "housing",

        // Education
        "tuition" to "education",
        "school" to "education",
        "college" to "education",
        "university" to "education",
        "course" to "education",
        "class" to "education",
        "book" to "education",
        "books" to "education",
        "textbook" to "education",
        "education" to "education",
        "training" to "education",
        "seminar" to "education",
        "workshop" to "education",
        "certification" to "education",
        "udemy" to "education",
        "coursera" to "education",
        "skillshare" to "education",

        // Family
        "family" to "family",
        "kids" to "family",
        "children" to "family",
        "baby" to "family",
        "gift" to "family",
        "present" to "family",
        "birthday" to "family",
        "anniversary" to "family",
        "wedding" to "family",
        "parents" to "family",

        // Charity
        "charity" to "charity",
        "donation" to "charity",
        "donate" to "charity",
        "fundraising" to "charity",
        "nonprofit" to "charity",

        // Invest
        "investment" to "invest",
        "invest" to "invest",
        "stock" to "invest",
        "stocks" to "invest",
        "crypto" to "invest",
        "bitcoin" to "invest",
        "savings" to "invest",
        "deposit" to "invest",
        "mutual fund" to "invest",
        "etf" to "invest",
        "trading" to "invest",

        // Income categories
        "salary" to "salary",
        "paycheck" to "salary",
        "wage" to "salary",
        "income" to "profit",
        "bonus" to "bonus",
        "business" to "business",
        "sales" to "business",
        "profit" to "profit",
        "revenue" to "profit",
        "allowance" to "subsidy",
        "stipend" to "subsidy",
        "refund" to "debt_collect",
        "reimbursement" to "debt_collect",
        "debt" to "debt_collect",
        "subsidy" to "subsidy",
    )

    /**
     * Combined keyword map (Vietnamese + English)
     */
    private val keywordCategoryMap: Map<String, String> = vietnameseKeywordCategoryMap + englishKeywordCategoryMap

    /**
     * Try to classify a transaction description using keywords.
     *
     * @param description The transaction description to classify
     * @return The category ID if a match is found, null otherwise
     */
    fun classifyByKeywords(description: String): String? {
        val lowerDescription = description.lowercase().trim()

        // First, try exact phrase matches (longer phrases first for accuracy)
        val sortedKeywords = keywordCategoryMap.keys.sortedByDescending { it.length }

        for (keyword in sortedKeywords) {
            if (lowerDescription.contains(keyword)) {
                return keywordCategoryMap[keyword]
            }
        }

        return null
    }

    /**
     * Classify a transaction, falling back to keyword matching if AI returns undefined.
     *
     * @param description The transaction description
     * @param aiCategory The category returned by AI/TFLite
     * @return The final category - AI category if not undefined, otherwise keyword match or undefined
     */
    fun classifyWithFallback(description: String, aiCategory: String): String {
        // If AI returned a specific category (not undefined), use it
        if (aiCategory != "undefined" && aiCategory != "general" && aiCategory != "other") {
            return aiCategory
        }

        // Try keyword matching as fallback
        val keywordCategory = classifyByKeywords(description)

        return keywordCategory ?: "undefined"
    }
}

