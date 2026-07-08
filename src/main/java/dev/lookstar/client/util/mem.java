//package dev.lookstar.client.util;
//
//public class mem {
//
//    private static final String[] nothing_to_see_here = new String[13];
//
//    static {
//        nothing_to_see_here[0] =  "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀    ";
//        nothing_to_see_here[1] =  "⠀⠀⠀⠀⣠⣶⡾⠏⠉⠙⠳⢦⡀⠀⠀⠀⢠⠞⠉⠙⠲⡀⠀    ";
//        nothing_to_see_here[2] =  "⠀⠀⠀⣴⠿⠏⠀⠀⠀⠀⠀⠀⢳⡀⠀⡏⠀⠀⠀⠀⠀⢷     ";
//        nothing_to_see_here[3] =  "⠀⠀⢠⣟⣋⡀⢀⣀⣀⡀⠀⣀⡀⣧⠀⢸⠀⠀⠀⠀⠀ ⡇    ";
//        nothing_to_see_here[4] =  "⠀⠀⢸⣯⡭⠁⠸⣛⣟⠆⡴⣻⡲⣿⠀⣸⠀⠀OK⠀ ⡇    ";
//        nothing_to_see_here[5] =  "⠀⠀⣟⣿⡭⠀⠀⠀⠀⠀⢱⠀⠀⣿⠀⢹⠀⠀⠀⠀⠀ ⡇    ";
//        nothing_to_see_here[6] =  "⠀⠀⠙⢿⣯⠄⠀⠀⠀⢀⡀⠀⠀⡿⠀⠀⡇⠀⠀⠀⠀⡼     ";
//        nothing_to_see_here[7] =  "⠀⠀⠀⠀⠹⣶⠆⠀⠀⠀⠀⠀⡴⠃⠀⠀⠘⠤⣄⣠⠞⠀     ";
//        nothing_to_see_here[8] =  "⠀⠀⠀⠀⠀⢸⣷⡦⢤⡤⢤⣞⣁⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀    ";
//        nothing_to_see_here[9] =  "⠀⠀⢀⣤⣴⣿⣏⠁⠀⠀⠸⣏⢯⣷⣖⣦⡀⠀⠀⠀⠀⠀⠀    ";
//        nothing_to_see_here[10] = "⢀⣾⣽⣿⣿⣿⣿⠛⢲⣶⣾⢉⡷⣿⣿⠵⣿⠀⠀⠀⠀⠀⠀    ";
//        nothing_to_see_here[11] = "⣼⣿⠍⠉⣿⡭⠉⠙⢺⣇⣼⡏⠀⠀⠀⣄⢸⠀⠀⠀⠀⠀⠀    ";
//        nothing_to_see_here[12] = "⣿⣿⣧⣀⣿.........⣀⣰⣏⣘⣆⣀⠀⠀                ";
//    }
//
//    private static final String[] definitely_not_a_cat = new String[13];
//
//    static {
//        definitely_not_a_cat[0]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        definitely_not_a_cat[1]  = "⠀⠀⠀⠀⠀⠀⠀⢀⣀⣀⣀⣀⡀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        definitely_not_a_cat[2]  = "⠀⠀⠀⠀⠀⠀⣰⠟⠀⠀⠀⠀⠙⢷⡀⠀⠀⠀⠀⠀⠀⠀";
//        definitely_not_a_cat[3]  = "⠀⠀⠀⠀⠀⢠⡏⠀⢀⣤⣤⡀⠀⠈⣧⠀⠀⠀⠀⠀⠀⠀";
//        definitely_not_a_cat[4]  = "⠀⠀⠀⠀⠀⢸⡇⠀⠿⠿⠿⠃⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀";
//        definitely_not_a_cat[5]  = "⠀⠀⠀⠀⠀⢸⡇⠀⢀⣀⣀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀";
//        definitely_not_a_cat[6]  = "⠀⠀⠀⠀⠀⠈⣧⠀⠈⠉⠁⠀⠀⣰⠃⠀⠀⠀⠀⠀⠀⠀";
//        definitely_not_a_cat[7]  = "⠀⠀⠀⠀⠀⠀⠘⢷⣄⠀⠀⣠⡾⠃⠀⠀⠀⠀⠀⠀⠀⠀";
//        definitely_not_a_cat[8]  = "⠀⠀⠀⠀⠀⠀⠀⢸⠉⠉⠉⡇⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        definitely_not_a_cat[9]  = "⠀⠀⠀⠀⠀⠀⢀⡞⠀CAT⠀⢳⡀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        definitely_not_a_cat[10] = "⠀⠀⠀⠀⠀⣠⠞⠀⠀⠀⠀⠀⠳⣄⠀⠀⠀⠀⠀⠀⠀⠀";
//        definitely_not_a_cat[11] = "⠀⠀⠀⠀⠘⠃⠀⠀⠀⠀⠀⠀⠀⠘⠃⠀⠀⠀⠀⠀⠀⠀";
//        definitely_not_a_cat[12] = "⠀⠀⠀⠀Nothing to see here⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//    }
//
//    private static final String[] code_reviewer = new String[13];
//
//    static {
//        code_reviewer[0]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        code_reviewer[1]  = "⠀⠀⠀⠀⠀⠀⠀⠀⢀⣤⣤⣀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        code_reviewer[2]  = "⠀⠀⠀⠀⠀⠀⠀⢰⠏⠀⠀⠙⣆⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        code_reviewer[3]  = "⠀⠀⠀⠀⠀⠀⠀⣿⠀ಠ⠀ಠ⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        code_reviewer[4]  = "⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⌓⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀";
//        code_reviewer[5]  = "⠀⠀⠀⠀⠀⠀⠀⠸⣆⠀⠀⠀⣰⠃⠀⠀⠀⠀⠀⠀⠀⠀";
//        code_reviewer[6]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠈⠳⠶⠞⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        code_reviewer[7]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        code_reviewer[8]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⣰⣿⣆⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        code_reviewer[9]  = "⠀⠀⠀⠀⠀⠀⠀⠀⣸⠃⠀⠘⣇⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        code_reviewer[10] = "⠀⠀⠀⠀⠀⠀⠀⠀I reviewed⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        code_reviewer[11] = "⠀⠀⠀⠀⠀⠀⠀your code.⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        code_reviewer[12] = "⠀⠀⠀⠀⠀⠀I have questions.⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//    }
//
//    private static final String[] ancient_artifact = new String[13];
//
//    static {
//        ancient_artifact[0]  = "⠀⠀⠀⠀⠀⠀⠀⠀⣀⣀⣀⣀⣀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        ancient_artifact[1]  = "⠀⠀⠀⠀⠀⠀⣠⠞⠉⠀⠀⠀⠉⠳⣄⠀⠀⠀⠀⠀⠀⠀";
//        ancient_artifact[2]  = "⠀⠀⠀⠀⠀⣰⠃⠀LEGACY⠀⠘⣆⠀⠀⠀⠀⠀⠀";
//        ancient_artifact[3]  = "⠀⠀⠀⠀⠀⣿⠀⠀⠀CODE⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀";
//        ancient_artifact[4]  = "⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀";
//        ancient_artifact[5]  = "⠀⠀⠀⠀⠀⣿⠀Author: ???⠀⣿⠀⠀⠀⠀⠀⠀";
//        ancient_artifact[6]  = "⠀⠀⠀⠀⠀⣿⠀Since: 2008⠀⣿⠀⠀⠀⠀⠀⠀";
//        ancient_artifact[7]  = "⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀";
//        ancient_artifact[8]  = "⠀⠀⠀⠀⠀⠸⣆⠀⠀⠀⠀⠀⠀⠀⣰⠃⠀⠀⠀⠀⠀⠀";
//        ancient_artifact[9]  = "⠀⠀⠀⠀⠀⠀⠙⢦⣀⠀⠀⠀⣀⡴⠃⠀⠀⠀⠀⠀⠀⠀";
//        ancient_artifact[10] = "⠀⠀⠀⠀⠀⠀⠀⠀⠈⠉⠉⠉⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        ancient_artifact[11] = "⠀⠀⠀DO NOT TOUCH⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        ancient_artifact[12] = "⠀⠀⠀IT STILL WORKS⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//    }
//
//    private static final String[] here_be_dragons = new String[13];
//
//    static {
//        here_be_dragons[0]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        here_be_dragons[1]  = "⠀⠀⠀⠀⠀⠀⠀⠀⣀⣤⣤⣀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        here_be_dragons[2]  = "⠀⠀⠀⠀⠀⠀⣠⡾⠋⠀⠀⠙⢷⣄⠀⠀⠀⠀⠀⠀⠀⠀";
//        here_be_dragons[3]  = "⠀⠀⠀⠀⠀⣰⠏⠀⣀⣀⣀⠀⠀⠹⣆⠀⠀⠀⠀⠀⠀⠀";
//        here_be_dragons[4]  = "⠀⠀⠀⠀⠀⣿⠀⣾⣿⣿⣿⣷⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀";
//        here_be_dragons[5]  = "⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀";
//        here_be_dragons[6]  = "⠀⠀⠀⠀⠀⠹⣆⠀DRAGON⠀⣰⠏⠀⠀⠀⠀⠀⠀";
//        here_be_dragons[7]  = "⠀⠀⠀⠀⠀⠀⠙⢷⣄⠀⠀⣠⡾⠋⠀⠀⠀⠀⠀⠀⠀⠀";
//        here_be_dragons[8]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠙⠿⠿⠋⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        here_be_dragons[9]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        here_be_dragons[10] = "⠀⠀⠀⠀⠀HERE BE DRAGONS⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        here_be_dragons[11] = "⠀⠀⠀⠀⠀DO NOT REFACTOR⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        here_be_dragons[12] = "⠀⠀⠀⠀⠀WITHOUT BACKUPS⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//    }
//
//    private static final String[] production = new String[13];
//
//    static {
//        production[0]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        production[1]  = "⠀⠀⠀⠀⠀⠀⠀⣠⣶⣶⣶⣄⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        production[2]  = "⠀⠀⠀⠀⠀⠀⣰⠟⠉⠀⠉⠻⣆⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        production[3]  = "⠀⠀⠀⠀⠀⠀⣿⠀🔥⠀🔥⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        production[4]  = "⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        production[5]  = "⠀⠀⠀⠀⠀⠀⣿⠀SERVER⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        production[6]  = "⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        production[7]  = "⠀⠀⠀⠀⠀⠀⠹⣆⠀⠀⠀⣰⠏⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        production[8]  = "⠀⠀⠀⠀⠀⠀⠀⠙⠳⠶⠞⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        production[9]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        production[10] = "⠀⠀⠀⠀⠀⠀ALL SYSTEMS⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        production[11] = "⠀⠀⠀⠀⠀⠀APPEAR NORMAL⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        production[12] = "⠀⠀⠀⠀⠀⠀(THEY ARE NOT)⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//    }
//
//    private static final String[] senior_dev = new String[13];
//
//    static {
//        senior_dev[0]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        senior_dev[1]  = "⠀⠀⠀⠀⠀⠀⠀⠀⣠⣤⣄⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        senior_dev[2]  = "⠀⠀⠀⠀⠀⠀⠀⢰⠏⠀⠙⣆⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        senior_dev[3]  = "⠀⠀⠀⠀⠀⠀⠀⣿⠀-⠀-⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        senior_dev[4]  = "⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⌓⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        senior_dev[5]  = "⠀⠀⠀⠀⠀⠀⠀⠹⣆⠀⠀⣰⠏⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        senior_dev[6]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠙⠳⠞⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        senior_dev[7]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        senior_dev[8]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        senior_dev[9]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        senior_dev[10] = "⠀⠀⠀WORKS ON MY MACHINE⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        senior_dev[11] = "⠀⠀⠀CLOSED AS NOT A BUG⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        senior_dev[12] = "⠀⠀⠀- SENIOR DEVELOPER⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//    }
//
//    private static final String[] forbidden_function = new String[13];
//
//    static {
//        forbidden_function[0]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        forbidden_function[1]  = "⠀⠀⠀⠀⠀╔══════════════╗⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        forbidden_function[2]  = "⠀⠀⠀⠀⠀║   WARNING    ║⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        forbidden_function[3]  = "⠀⠀⠀⠀⠀╚══════════════╝⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        forbidden_function[4]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        forbidden_function[5]  = "⠀⠀⠀⠀⠀YOU FOUND THE⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        forbidden_function[6]  = "⠀⠀⠀⠀⠀FORBIDDEN⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        forbidden_function[7]  = "⠀⠀⠀⠀⠀FUNCTION⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        forbidden_function[8]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        forbidden_function[9]  = "⠀⠀⠀⠀⠀LAST MODIFIED⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        forbidden_function[10] = "⠀⠀⠀⠀⠀2014-03-18⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        forbidden_function[11] = "⠀⠀⠀⠀⠀NOBODY KNOWS WHY⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        forbidden_function[12] = "⠀⠀⠀⠀⠀BUT IT WORKS⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//    }
//
//    private static final String[] easter_egg = new String[13];
//
//    static {
//        easter_egg[0]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        easter_egg[1]  = "⠀⠀⠀⠀⠀⠀⣠⣤⣤⣤⣄⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        easter_egg[2]  = "⠀⠀⠀⠀⠀⣰⠏⠀⠀⠀⠙⣆⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        easter_egg[3]  = "⠀⠀⠀⠀⠀⣿⠀(•‿•)⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        easter_egg[4]  = "⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        easter_egg[5]  = "⠀⠀⠀⠀⠀⣿⠀HELLO⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        easter_egg[6]  = "⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        easter_egg[7]  = "⠀⠀⠀⠀⠀⠹⣆⠀⠀⠀⣰⠏⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        easter_egg[8]  = "⠀⠀⠀⠀⠀⠀⠙⠳⠶⠞⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        easter_egg[9]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        easter_egg[10] = "⠀⠀⠀CONGRATULATIONS⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        easter_egg[11] = "⠀⠀⠀YOU READ THE SOURCE⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        easter_egg[12] = "⠀⠀⠀HAVE A COOKIE 🍪⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//    }
//
//    private static final String[] bug_hunter = new String[13];
//
//    static {
//        bug_hunter[0]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        bug_hunter[1]  = "⠀⠀⠀⠀⠀⠀⣠⣶⣶⣶⣄⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        bug_hunter[2]  = "⠀⠀⠀⠀⠀⢰⠏⠀⠀⠀⠹⣆⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        bug_hunter[3]  = "⠀⠀⠀⠀⠀⣿⠀🐞⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        bug_hunter[4]  = "⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        bug_hunter[5]  = "⠀⠀⠀⠀⠀⣿⠀FOUND⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        bug_hunter[6]  = "⠀⠀⠀⠀⠀⣿⠀A BUG⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        bug_hunter[7]  = "⠀⠀⠀⠀⠀⠹⣆⠀⠀⠀⣰⠏⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        bug_hunter[8]  = "⠀⠀⠀⠀⠀⠀⠙⠳⠶⠞⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        bug_hunter[9]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        bug_hunter[10] = "⠀⠀⠀IT'S A FEATURE⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        bug_hunter[11] = "⠀⠀⠀NOW⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        bug_hunter[12] = "⠀⠀⠀CLOSE TICKET⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//    }
//
//    private static final String[] friday_deploy = new String[13];
//
//    static {
//        friday_deploy[0]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        friday_deploy[1]  = "⠀⠀⠀⠀⠀⠀⠀⠀⣀⣀⣀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        friday_deploy[2]  = "⠀⠀⠀⠀⠀⠀⢠⡾⠋⠉⠙⢷⡀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        friday_deploy[3]  = "⠀⠀⠀⠀⠀⠀⣿⠀FRIDAY⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        friday_deploy[4]  = "⠀⠀⠀⠀⠀⠀⣿⠀DEPLOY⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        friday_deploy[5]  = "⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        friday_deploy[6]  = "⠀⠀⠀⠀⠀⠀⣿⠀💀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        friday_deploy[7]  = "⠀⠀⠀⠀⠀⠀⠹⣦⠀⠀⠀⣴⠏⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        friday_deploy[8]  = "⠀⠀⠀⠀⠀⠀⠀⠈⠳⠶⠞⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        friday_deploy[9]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        friday_deploy[10] = "⠀⠀⠀ARE YOU SURE?⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        friday_deploy[11] = "⠀⠀⠀YES / YES⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        friday_deploy[12] = "⠀⠀⠀NO OPTION FOUND⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//    }
//
//    private static final String[] ancient_code = new String[13];
//
//    static {
//        ancient_code[0]  = "⠀⠀⠀⠀⠀⠀⠀⠀⣀⣤⣤⣀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        ancient_code[1]  = "⠀⠀⠀⠀⠀⠀⣠⠞⠉⠀⠀⠉⠳⣄⠀⠀⠀⠀⠀⠀⠀⠀";
//        ancient_code[2]  = "⠀⠀⠀⠀⠀⣰⠃⠀ANCIENT⠀⣆⠀⠀⠀⠀⠀⠀⠀";
//        ancient_code[3]  = "⠀⠀⠀⠀⠀⣿⠀⠀⠀CODE⠀⠀⣿⠀⠀⠀⠀⠀⠀";
//        ancient_code[4]  = "⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀";
//        ancient_code[5]  = "⠀⠀⠀⠀⠀⣿⠀AGE: 18Y⠀⣿⠀⠀⠀⠀⠀⠀";
//        ancient_code[6]  = "⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀";
//        ancient_code[7]  = "⠀⠀⠀⠀⠀⣿⠀OWNER:?⠀⣿⠀⠀⠀⠀⠀⠀⠀";
//        ancient_code[8]  = "⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀";
//        ancient_code[9]  = "⠀⠀⠀⠀⠀⠹⣆⠀⠀⠀⠀⠀⣰⠏⠀⠀⠀⠀⠀⠀";
//        ancient_code[10] = "⠀⠀⠀⠀⠀⠀⠙⠳⠶⠶⠞⠋⠀⠀⠀⠀⠀⠀⠀⠀";
//        ancient_code[11] = "⠀⠀DO NOT MODIFY⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        ancient_code[12] = "⠀⠀IT MAY AWAKEN⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//    }
//
//    private static final String[] stackoverflow_wizard = new String[13];
//
//    static {
//        stackoverflow_wizard[0]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        stackoverflow_wizard[1]  = "⠀⠀⠀⠀⠀⠀⠀⠀⢀⣤⣄⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        stackoverflow_wizard[2]  = "⠀⠀⠀⠀⠀⠀⠀⣰⠏⠉⠹⣆⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        stackoverflow_wizard[3]  = "⠀⠀⠀⠀⠀⠀⠀⣿⠀🧙⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        stackoverflow_wizard[4]  = "⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        stackoverflow_wizard[5]  = "⠀⠀⠀⠀⠀⠀⠀⣿⠀COPY⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        stackoverflow_wizard[6]  = "⠀⠀⠀⠀⠀⠀⠀⣿⠀PASTE⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        stackoverflow_wizard[7]  = "⠀⠀⠀⠀⠀⠀⠀⠹⣆⠀⠀⣰⠏⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        stackoverflow_wizard[8]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠙⠳⠞⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        stackoverflow_wizard[9]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        stackoverflow_wizard[10] = "⠀⠀⠀MAGICAL FIX⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        stackoverflow_wizard[11] = "⠀⠀⠀DO NOT ASK WHY⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        stackoverflow_wizard[12] = "⠀⠀⠀IT WORKS⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//    }
//
//    private static final String[] final_review = new String[13];
//
//    static {
//        final_review[0]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        final_review[1]  = "⠀⠀⠀⠀⠀⠀⠀⠀⣠⣤⣄⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        final_review[2]  = "⠀⠀⠀⠀⠀⠀⠀⢰⠏⠀⠙⣆⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        final_review[3]  = "⠀⠀⠀⠀⠀⠀⠀⣿⠀ಠ_ಠ⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        final_review[4]  = "⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        final_review[5]  = "⠀⠀⠀⠀⠀⠀⠀⣿⠀LGTM⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        final_review[6]  = "⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        final_review[7]  = "⠀⠀⠀⠀⠀⠀⠀⣿⠀BUT...⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀";
//        final_review[8]  = "⠀⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        final_review[9]  = "⠀⠀⠀⠀⠀⠀⠀⠹⣦⠀⠀⣴⠏⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        final_review[10] = "⠀⠀⠀⠀⠀⠀⠀⠀⠙⠳⠞⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        final_review[11] = "⠀⠀1 COMMENT LEFT⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        final_review[12] = "⠀⠀+342 NEW CHANGES⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//    }
//
//    private static final String[] monitoring = new String[13];
//
//    static {
//        monitoring[0]  = "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        monitoring[1]  = "⠀⠀⠀⠀⠀⠀⠀⣠⣶⣶⣄⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        monitoring[2]  = "⠀⠀⠀⠀⠀⠀⣸⠋⠀⠀⠙⣇⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        monitoring[3]  = "⠀⠀⠀⠀⠀⠀⣿⠀99%⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        monitoring[4]  = "⠀⠀⠀⠀⠀⠀⣿⠀CPU⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        monitoring[5]  = "⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        monitoring[6]  = "⠀⠀⠀⠀⠀⠀⣿⠀OK⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        monitoring[7]  = "⠀⠀⠀⠀⠀⠀⣿⠀⠀⠀⠀⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        monitoring[8]  = "⠀⠀⠀⠀⠀⠀⠹⣆⠀⠀⣰⠏⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        monitoring[9]  = "⠀⠀⠀⠀⠀⠀⠀⠙⠳⠞⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        monitoring[10] = "⠀⠀⠀ALERTS: 127⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        monitoring[11] = "⠀⠀⠀IGNORED: 127⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//        monitoring[12] = "⠀⠀⠀EVERYTHING FINE⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀";
//    }
//
//}
