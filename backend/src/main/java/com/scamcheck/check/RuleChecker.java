package com.scamcheck.check;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Looks for known scam patterns in English, Hinglish and Hindi. */
public class RuleChecker {

    private record Rule(String id, String title, String why, double weight, Pattern pattern) {
    }

    // "do not share your OTP" is advice, not a scam
    private static final Pattern NEGATED_BEFORE =
            Pattern.compile("(?:not|never|don'?t|kabhi|nahi|न|नहीं)\\s+(?:\\S+\\s+){0,2}$", flags());
    private static final Pattern NEGATED_AFTER =
            Pattern.compile("^\\s*(?:\\S+\\s+){0,5}?(?:mat|nahi|na|न|नहीं)(?![\\p{L}\\p{M}])", flags());

    private static final List<Rule> RULES = List.of(
            rule("secret", "Asks for a secret code",
                    "Banks and companies never ask for your OTP, PIN or CVV.", 0.65,
                    "(?:share|send|tell|give|submit|enter|provide|forward)\\b[^.!?\\n]{0,40}\\b(?:otp|upi pin|pin|cvv|password|\\d.?digit code)\\b"
                            + "|\\b(?:otp|upi pin|pin|cvv|code)\\b[^.!?\\n]{0,15}\\b(?:batao|bataiye|batayein|bata do|bhejo|bhej de|bhej do|daalein|daaliye|daalo|dalo|dijiye|share kijiye|share karein)\\b"
                            + "|(?:पिन|ओटीपी)\\s*(?:डालें|बताएं|भेजें|साझा करें)"),
            rule("receive_pin", "PIN to receive money",
                    "You never need a UPI PIN to receive money. A PIN only sends it.", 0.6,
                    "\\b(?:receive|get|claim|paane|pane)\\b[^.!?\\n]{0,40}\\bpin\\b|\\bpin\\b[^.!?\\n]{0,30}\\b(?:to receive|to get|to claim)\\b"
                            + "|\\bqr code\\b[^.!?\\n]{0,30}\\bpin\\b|पाने के लिए[^.!?\\n]{0,25}पिन"),
            rule("arrest", "Threat of police or arrest",
                    "Police and courts do not arrest people over a call or message.", 0.6,
                    "\\bdigital arrest\\b|\\b(?:arrest warrant|avoid arrest|warna arrest|police case)\\b|\\blegal notice\\b"
                            + "|\\bthis is (?:the )?(?:cbi|ed|customs|police|narcotics)\\b|\\bmoney laundering\\b"),
            rule("block", "Threat to block your account",
                    "Scammers say your account will close so you act without checking.", 0.4,
                    "\\b(?:account|card|sim|upi|kyc|number|whatsapp|connection|electricity|fastag)\\b[^.!?\\n]{0,50}"
                            + "\\b(?:block(?:ed)?|suspend(?:ed|ing)?|de-?activated?|disconnect(?:ed)?|cut|blacklisted|closed|locked|band ho|kat jayega|expired)\\b"
                            + "|(?:बंद (?:हो|कर दिया) जा[एय]+गा|काट दिया जाएगा)"),
            rule("prize", "Prize or lottery",
                    "You cannot win a lottery you never entered.", 0.55,
                    "\\b(?:lottery|lucky draw|jackpot|kbc|k\\.b\\.c|winning (?:fund|amount|price|prize)|awarded)\\b|\\b(?:you(?:'ve| have)? won|winner)\\b(?!['’])|\\bclaim (?:your )?(?:prize|reward)\\b|लॉटरी|इनाम"),
            rule("fee", "Pay first to get something",
                    "Real jobs, loans, prizes and refunds do not ask for a fee first.", 0.5,
                    "\\b(?:processing|registration|file|clearance|delivery|joining)\\s+(?:fee|charge)s?\\b|\\b(?:refundable )?security deposit\\b"
                            + "|\\bcharge bhejo\\b"),
            rule("remote_app", "Asks you to install an app",
                    "Screen-sharing apps let the other person control your phone.", 0.6,
                    "\\b(?:anydesk|teamviewer|quick ?support|rustdesk)\\b|\\.apk\\b"),
            rule("easy_money", "Easy money offer",
                    "Guaranteed profit or big pay for tiny tasks is a common trap.", 0.5,
                    "\\b(?:guaranteed returns?|double (?:your )?money|paisa double|pakka munafa|vip group)\\b"
                            + "|\\b(?:earn|kamaye|kamao|kamaen)\\b[^.!?\\n]{0,40}\\b(?:daily|per day|roz|from home|day)\\b|\\broz\\b[^.!?\\n]{0,25}\\bkama"
                            + "|\\b(?:crypto|forex|share market)\\b[^\\n]{0,60}\\b(?:teach|join|profit|munafa|group)\\b"
                            + "|\\bpart.?time job\\b|\\b(?:virtual orders?|increase the sales|simple tasks?|complete the tasks?)\\b|\\bwithout documents\\b|\\bbina document\\b"),
            rule("family", "Pretends to be family",
                    "Call the person on their old number before sending any money.", 0.5,
                    "\\b(?:this is my new number|new number)\\b[^\\n]{0,60}\\b(?:send|money|bhej)|\\bis number par\\b[^.!?\\n]{0,25}\\bbhej"
                            + "|\\b(?:by mistake|galti se)\\b[^\\n]{0,60}\\b(?:return|wapas|send back)\\b"),
            rule("urgent", "Rushes you",
                    "Pressure to act right now is there to stop you from thinking.", 0.2,
                    "\\b(?:urgent(?:ly)?|immediately|turant|abhi|act now|within \\d+ (?:hours?|minutes?)|\\d+ ghante|expires? today|final warning|last chance)\\b|तुरंत"),
            rule("kyc", "KYC update by message",
                    "Update KYC only in the bank's own app or at a branch.", 0.3,
                    "\\b(?:k[-. ]?y[-. ]?c|e-?kyc|pan ?card|pan|aadhaa?r|yono|sim)\\b[^.!?\\n]{0,40}\\b(?:updat\\w*|expired?|pending|verification|karein)\\b"
                            + "|\\b(?:update|complete|verify|submit)\\b[^.!?\\n]{0,25}\\b(?:k[-. ]?y[-. ]?c|pan ?card|pan|aadhaa?r)\\b|केवाईसी"),
            rule("points", "Reward points about to expire",
                    "Check reward points only inside your bank's app.", 0.4,
                    "\\b(?:reward|bonus)\\s+points?\\b[^\\n]{0,60}\\b(?:expir\\w*|redeem|claim)\\b|\\bredeem\\b[^\\n]{0,40}\\bpoints?\\b"),
            rule("free_money", "Unexpected money or donation",
                    "Strangers do not give away large sums of money.", 0.5,
                    "\\b(?:donat\\w+|charity fund|relief fund|compensation)\\b[^\\n]{0,80}\\b(?:contact|claim|million|crore|usd)\\b"
                            + "|\\b(?:million|crore|lakhs?)\\b[^\\n]{0,60}\\b(?:claim|donat\\w+|contact me)\\b"
                            + "|\\b(?:tower|tawer)\\b[^\\n]{0,60}\\b(?:rent|advance\\w*|lagwa\\w*)\\b"),
            rule("game_wallet", "Money waiting in a game account",
                    "Fake game apps show a balance to make you deposit your own money.", 0.45,
                    "\\b(?:rummy|teen patti|casino|wallet|game)\\b[^\\n]{0,60}\\bwithdraw\\w*\\b|\\bwithdraw (?:it )?now\\b"));

    private static final Pattern ZERO_IN_WORD = Pattern.compile("(?<=[a-z])0(?=[a-z])", flags());

    // cab ride PINs are meant to be shared with the driver
    private static final Pattern RIDE_PIN = Pattern.compile("\\b(?:ride|trip) (?:pin|otp)\\b", flags());

    public List<Finding> check(String text) {
        // "W0N" and "Y0NO" read as "WON" and "YONO". Same length, so positions still match
        String plain = ZERO_IN_WORD.matcher(text).replaceAll("o");
        List<Finding> found = new ArrayList<>();
        for (Rule rule : RULES) {
            Matcher m = rule.pattern().matcher(plain);
            while (m.find()) {
                if (rule.id().equals("secret") && isWarning(text, m)) {
                    continue;
                }
                found.add(new Finding(rule.id(), rule.title(), rule.why(), rule.weight(), m.start(), m.end()));
                break; // one hit per rule is enough
            }
        }
        return found;
    }

    private static boolean isWarning(String text, Matcher m) {
        return RIDE_PIN.matcher(m.group()).find()
                || NEGATED_BEFORE.matcher(text.substring(0, m.start())).find()
                || NEGATED_AFTER.matcher(text.substring(m.end())).find();
    }

    private static Rule rule(String id, String title, String why, double weight, String regex) {
        return new Rule(id, title, why, weight, Pattern.compile(regex, flags()));
    }

    private static int flags() {
        return Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    }
}
