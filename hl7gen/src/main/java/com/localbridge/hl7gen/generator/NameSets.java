package com.localbridge.hl7gen.generator;

import java.util.Map;

/**
 * Ethnicity-aware name data.
 * Last names are ethnic (inherited). First names cross ethnic lines at
 * realistic rates defined in FIRST_NAME_OWN_PROBABILITY.
 */
public final class NameSets {

    private NameSets() {}

    // US population weights (Census 2020 approximate)
    public static final String[] ETHNICITIES = {
        "caucasian", "hispanic", "african_american", "indian"
    };
    public static final double[] ETHNICITY_WEIGHTS = { 0.60, 0.19, 0.13, 0.04 };

    // Probability first name matches last-name ethnicity
    public static final Map<String,Double> FIRST_NAME_OWN_PROBABILITY = Map.of(
        "caucasian",        0.90,
        "hispanic",         0.78,
        "african_american", 0.82,
        "indian",           0.72
    );

    // ── Caucasian ─────────────────────────────────────────────────────────────
    public static final String[] CAUCASIAN_MALE = {
        "James","John","Robert","Michael","William","David","Richard","Joseph","Thomas","Charles",
        "Christopher","Daniel","Matthew","Anthony","Mark","Donald","Steven","Paul","Andrew","Joshua",
        "Kenneth","Kevin","Brian","George","Timothy","Ronald","Edward","Jason","Jeffrey","Ryan",
        "Gary","Jacob","Nicholas","Eric","Jonathan","Stephen","Larry","Justin","Scott","Brandon",
        "Frank","Raymond","Gregory","Samuel","Benjamin","Patrick","Jack","Dennis","Tyler","Harold",
        "Walter","Arthur","Ethan","Nathan","Dylan","Connor","Logan","Austin","Zachary","Trevor",
        "Chad","Bradley","Kyle","Derek","Blake","Cody"
    };
    public static final String[] CAUCASIAN_FEMALE = {
        "Mary","Patricia","Jennifer","Linda","Barbara","Elizabeth","Susan","Jessica","Sarah","Karen",
        "Lisa","Nancy","Betty","Margaret","Sandra","Ashley","Dorothy","Kimberly","Emily","Donna",
        "Michelle","Carol","Amanda","Melissa","Deborah","Stephanie","Rebecca","Sharon","Laura","Cynthia",
        "Kathleen","Amy","Angela","Shirley","Anna","Brenda","Pamela","Emma","Nicole","Helen",
        "Samantha","Katherine","Christine","Debra","Rachel","Carolyn","Janet","Catherine","Heather","Ruth",
        "Gloria","Diane","Julie","Amber","Megan","Hannah","Abigail","Madison","Olivia","Brittany",
        "Chelsea","Courtney","Lauren"
    };
    public static final String[] CAUCASIAN_MIDDLE = {
        "Ann","Marie","Lynn","Lee","Mae","Rose","Jean","Kay","Ray","Dale",
        "Wayne","Dean","Alan","Scott","Keith","Todd","Jane","Grace","Hope","Dawn",
        "Faye","Glen","Earl","Beth","Jo","Lou","Rae","Gail","Joy","Ruth",
        "James","Allen","Thomas","Robert","Michael","William","David"
    };
    public static final String[] CAUCASIAN_LAST = {
        "Smith","Johnson","Williams","Brown","Jones","Miller","Davis","Wilson","Anderson","Thomas",
        "Taylor","Moore","Jackson","Martin","Thompson","White","Harris","Clark","Lewis","Lee",
        "Walker","Young","Allen","King","Wright","Scott","Hill","Green","Adams","Nelson",
        "Baker","Hall","Carter","Roberts","Turner","Phillips","Evans","Collins","Stewart","Morris",
        "Rogers","Reed","Cook","Morgan","Bell","Murphy","Bailey","Cooper","Richardson","Cox",
        "Howard","Ward","Brooks","Kelly","Sanders","Price","Bennett","Wood","Barnes","Ross",
        "Henderson","Coleman","Jenkins","Perry","Powell","Long","Patterson","Hughes","Butler","Simmons"
    };

    // ── Hispanic ──────────────────────────────────────────────────────────────
    public static final String[] HISPANIC_MALE = {
        "Carlos","Juan","Miguel","Jose","Luis","Antonio","Francisco","Jorge","Manuel","Pedro",
        "Alejandro","Ricardo","Eduardo","Fernando","Roberto","Diego","Raul","Hector","Sergio","Andres",
        "Rafael","Oscar","Victor","Arturo","Enrique","Ernesto","Mario","Alfredo","Gerardo","Gustavo",
        "Ignacio","Javier","Leonardo","Marco","Nicolas","Pablo","Ramon","Ruben","Santiago","Xavier",
        "Armando","Bernardo","Cesar","Emilio","Felipe","Gilberto","Guillermo","Ismael","Ivan","Jesus"
    };
    public static final String[] HISPANIC_FEMALE = {
        "Maria","Ana","Carmen","Rosa","Elena","Isabel","Sofia","Lucia","Gabriela","Valentina",
        "Daniela","Adriana","Patricia","Margarita","Guadalupe","Alejandra","Monica","Fernanda","Claudia","Veronica",
        "Alicia","Beatriz","Cecilia","Diana","Esperanza","Gloria","Irene","Josefina","Laura","Liliana",
        "Lorena","Luisa","Magdalena","Martha","Mercedes","Natalia","Norma","Paula","Pilar","Raquel",
        "Rebeca","Sandra","Silvia","Susana","Teresa","Yolanda","Blanca","Catalina","Dolores","Leticia"
    };
    public static final String[] HISPANIC_MIDDLE = {
        "Maria","Jose","Luis","Ana","Rosa","Carmen","Elena","Francisco","Antonio","Isabel",
        "Guadalupe","Jesus","Alejandro","Sofia","Lucia","Eduardo","Fernando","Patricia","Gabriela","Angel"
    };
    public static final String[] HISPANIC_LAST = {
        "Garcia","Rodriguez","Martinez","Lopez","Gonzalez","Hernandez","Perez","Sanchez","Ramirez","Torres",
        "Flores","Rivera","Gomez","Diaz","Cruz","Morales","Reyes","Ramos","Gutierrez","Ortiz",
        "Chavez","Mendez","Aguilar","Vega","Castro","Vargas","Delgado","Castillo","Jimenez","Moreno",
        "Romero","Alvarez","Ruiz","Blanco","Fuentes","Herrera","Medina","Molina","Nunez","Rios",
        "Salazar","Soto","Valdez","Vasquez","Mendoza","Cabrera","Campos","Carrillo","Cervantes","Contreras",
        "Estrada","Figueroa","Franco","Galvan","Guerrero","Guzman","Luna","Marquez","Montes","Montoya",
        "Mora","Munoz","Navarro","Padilla","Pena","Serrano","Silva","Suarez","Espinoza"
    };

    // ── African American ──────────────────────────────────────────────────────
    public static final String[] AFRICAN_AMERICAN_MALE = {
        "Darius","Malik","Jamal","DeShawn","Terrell","Marcus","Damon","Andre","Tyrone","Deonte",
        "Lamar","Jalen","Kendrick","Isaiah","Elijah","Jordan","Trevon","Jaylen","Devin","Jermaine",
        "Antoine","Darnell","DeAndre","Dominique","Donte","Hakeem","Jabari","Javion","Jerome","Kevon",
        "LaMarcus","Leroy","Marquis","Maurice","Rasheed","Reggie","Roderick","Shaquille","Tavon","Terell",
        "Thaddeus","Travon","Tremaine","Tyrell","Tyriq","Undre","Vernon","Vince","Willie","Xavier",
        "Zaire","Zion","Desmond","Damien","Cornell","Clarence"
    };
    public static final String[] AFRICAN_AMERICAN_FEMALE = {
        "Aisha","Keisha","Latoya","Tamika","Shanice","Monique","Jasmine","Aaliyah","Destiny","Imani",
        "Tiffany","Chantel","Ebony","Tiara","Janelle","Nadia","Simone","Rochelle","Aliyah","Brianna",
        "Deja","Diamond","Essence","Gabrielle","Heaven","Iesha","Jada","Janae","Jazmine","Kendra",
        "Kiara","Lakeisha","Latasha","Latisha","Leah","Leilani","Lexus","Londyn","Lyric","Makena",
        "Malika","Marshae","Miracle","Nakia","Nyla","Precious","Quiana","Raven","Renee","Rhonda",
        "Sade","Shanell","Shante","Shayla","Shonda","Tanesha","Tanisha","Tierra","Unique"
    };
    public static final String[] AFRICAN_AMERICAN_MIDDLE = {
        "Darnell","Lamar","Renee","Nicole","Denise","Antoine","Jerome","Michelle","Monique","Lynette",
        "Marie","Ann","Jean","Ray","Lee","Wayne","Dale","Elaine","Dionne","Yvette",
        "Rochelle","Shaun","Devon","Andre","Marcus","Malik","Jamal","Simone","Imani","Destiny"
    };
    public static final String[] AFRICAN_AMERICAN_LAST = {
        "Johnson","Williams","Brown","Jones","Davis","Wilson","Moore","Jackson","Harris","Thomas",
        "Robinson","Walker","Allen","Hall","Young","King","Wright","Hill","Green","Adams",
        "Baker","Nelson","Carter","Mitchell","Morgan","Jefferson","Washington","Freeman","Coleman","Jenkins",
        "Booker","Burrell","Byrd","Canady","Chandler","Chavis","Colbert","Coles","Copeland","Dates",
        "Dillard","Douglas","Dunbar","Durant","Edmonds","Erving","Everett","Faulkner","Fields","Gaines",
        "Gilliam","Goins","Graham","Grant","Grayson","Hardaway","Hargrove","Harrington","Hawkins","Haynes",
        "Hollis","Holloway","Holmes","Howell","Ingram","Jamison","Jeter","Lattimore","Lawson","Malone",
        "Manning","Mays","McCall","McCoy","Merritt","Miles","Monroe","Montgomery","Norman","Norwood","Owens","Parker"
    };

    // ── Indian (South Asian) ──────────────────────────────────────────────────
    public static final String[] INDIAN_MALE = {
        "Arjun","Raj","Vikram","Anil","Pradeep","Suresh","Ramesh","Nikhil","Rohit","Sanjay",
        "Vivek","Amit","Deepak","Rahul","Kiran","Anand","Ravi","Naveen","Varun","Akash",
        "Ajay","Akhil","Alok","Aryan","Ashish","Ashok","Avinash","Bharat","Chetan","Dev",
        "Dinesh","Ganesh","Gaurav","Girish","Gopal","Hardik","Harish","Hemant","Ishaan","Jayesh",
        "Kartik","Krishna","Kunal","Madhav","Mahesh","Manish","Mayank","Mihir","Mohan","Mukesh",
        "Neel","Nilesh","Nitin","Pankaj","Pranav","Praveen","Rajesh","Rakesh","Rohan","Sachin",
        "Sandeep","Saurabh","Shyam","Siddharth","Sumit","Sunil","Tushar"
    };
    public static final String[] INDIAN_FEMALE = {
        "Priya","Sunita","Anita","Meera","Deepa","Kavitha","Lakshmi","Radha","Sonia","Anjali",
        "Pooja","Neha","Preeti","Divya","Shreya","Nisha","Rekha","Usha","Geeta","Parvati",
        "Aarti","Akansha","Amrita","Ananya","Archana","Asha","Bhavana","Chitra","Disha","Durga",
        "Ekta","Gayatri","Hema","Indira","Jyoti","Kamla","Kavya","Keerthi","Komal","Kritika",
        "Lata","Leela","Madhuri","Manisha","Maya","Minal","Nandini","Nidhi","Rachna","Rani",
        "Renu","Ritu","Sadhana","Sangeeta","Savita","Seema","Shanti","Shilpa","Sneha","Sudha",
        "Swati","Uma","Vandana","Veena","Vidya","Yamini"
    };
    public static final String[] INDIAN_MIDDLE = {
        "Kumar","Raj","Devi","Lal","Prasad","Nath","Das","Ram","Kumari","Chandra",
        "Hari","Narayan","Shankar","Sai","Ravi","Mohan","Gopal","Krishna","Lakshmi","Anand"
    };
    public static final String[] INDIAN_LAST = {
        "Patel","Sharma","Gupta","Kumar","Singh","Shah","Mehta","Joshi","Nair","Reddy",
        "Iyer","Rao","Bhat","Pillai","Menon","Verma","Malhotra","Kapoor","Khanna","Agarwal",
        "Ahuja","Anand","Arora","Bajaj","Banerjee","Basu","Bhatt","Bhattacharya","Bose","Chakraborty",
        "Chandra","Chatterjee","Chaturvedi","Chaudhary","Chopra","Das","Dasgupta","Datta","Deshpande","Desai",
        "Dixit","Dubey","Dutta","Dwivedi","Gandhi","Ganguly","Garg","Ghosh","Gill","Goyal",
        "Jain","Kaur","Kulkarni","Mathur","Mishra","Mukherjee","Murthy","Nanda","Narayanan","Naidu",
        "Pandey","Pandya","Parekh","Parikh","Prasad","Rai","Rastogi","Saha","Saxena","Sen",
        "Seth","Shukla","Sinha","Srinivasan","Srivastava","Thakur","Tiwari","Trivedi","Varma","Yadav"
    };

    // ── Lookup helpers ────────────────────────────────────────────────────────

    public static String[] getMaleNames(String ethnicity) {
        return switch (ethnicity) {
            case "hispanic"         -> HISPANIC_MALE;
            case "african_american" -> AFRICAN_AMERICAN_MALE;
            case "indian"           -> INDIAN_MALE;
            default                 -> CAUCASIAN_MALE;
        };
    }

    public static String[] getFemaleNames(String ethnicity) {
        return switch (ethnicity) {
            case "hispanic"         -> HISPANIC_FEMALE;
            case "african_american" -> AFRICAN_AMERICAN_FEMALE;
            case "indian"           -> INDIAN_FEMALE;
            default                 -> CAUCASIAN_FEMALE;
        };
    }

    public static String[] getMiddleNames(String ethnicity) {
        return switch (ethnicity) {
            case "hispanic"         -> HISPANIC_MIDDLE;
            case "african_american" -> AFRICAN_AMERICAN_MIDDLE;
            case "indian"           -> INDIAN_MIDDLE;
            default                 -> CAUCASIAN_MIDDLE;
        };
    }

    public static String[] getLastNames(String ethnicity) {
        return switch (ethnicity) {
            case "hispanic"         -> HISPANIC_LAST;
            case "african_american" -> AFRICAN_AMERICAN_LAST;
            case "indian"           -> INDIAN_LAST;
            default                 -> CAUCASIAN_LAST;
        };
    }

    // HL7 race code by ethnicity (best-effort mapping for PID-10)
    public static String[] getRaceCode(String ethnicity) {
        return switch (ethnicity) {
            case "african_american" -> new String[]{"2054-5","Black or African American"};
            case "indian"           -> new String[]{"2028-9","Asian"};
            default                 -> new String[]{"2106-3","White"};
        };
    }
}
